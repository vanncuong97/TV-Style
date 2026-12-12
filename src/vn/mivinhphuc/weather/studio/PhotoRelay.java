package vn.mivinhphuc.weather.studio;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.SystemClock;
import android.util.Base64;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONException;
import org.json.JSONObject;

/** A single, short-lived exchange. Only the receive token goes in TV request headers. */
final class PhotoRelay implements AutoCloseable {
    private static final int MAX_PACKET = 1_850_000;
    private static final int IV_LENGTH = 12;
    private final String sendToken;
    private final String receiveToken;
    private final byte[] key = new byte[32];
    final long deadline;

    static final class Expired extends IOException {}
    static final class BadPhoto extends IOException {}

    static PhotoRelay start() throws IOException, JSONException {
        long started = SystemClock.elapsedRealtime();
        byte[] response = post("/api/session", null, 4096);
        JSONObject session = new JSONObject(new String(response, StandardCharsets.UTF_8));
        String send = session.getString("sendToken");
        String receive = session.getString("receiveToken");
        int seconds = session.getInt("expiresIn");
        if (!send.matches("[a-zA-Z0-9_-]{43}") || !receive.matches("[a-zA-Z0-9_-]{43}")
                || send.equals(receive) || seconds <= 0) throw new IOException();
        return new PhotoRelay(send, receive, started + Math.min(300, seconds) * 1000L);
    }

    private PhotoRelay(String send, String receive, long deadline) {
        this.sendToken = send;
        this.receiveToken = receive;
        this.deadline = deadline;
        new SecureRandom().nextBytes(key);
    }

    Bitmap qr() throws Exception {
        int flags = Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING;
        String link = RelayAddress.ORIGIN + "/#" + sendToken + "." + Base64.encodeToString(key, flags);
        return QrImage.draw(link);
    }

    List<byte[]> receive() throws IOException, GeneralSecurityException {
        if (SystemClock.elapsedRealtime() >= deadline) throw new Expired();
        byte[] encrypted = post("/api/receive", receiveToken, MAX_PACKET);
        if (SystemClock.elapsedRealtime() >= deadline) throw new Expired();
        return encrypted == null ? null : decrypt(encrypted, key);
    }

    @Override public void close() {
        Arrays.fill(key, (byte) 0);
        try {
            post("/api/close", receiveToken, 0);
        } catch (IOException | RuntimeException ignored) {
            // A disconnected TV cannot close the session. The relay also enforces the expiry.
        }
    }

    private static byte[] post(String path, String token, int limit) throws IOException {
        URL url = new URL(RelayAddress.ORIGIN + path);
        if (!"https".equals(url.getProtocol())) throw new IOException();
        HttpsURLConnection request = (HttpsURLConnection)url.openConnection();
        try {
            request.setConnectTimeout(6000);
            request.setReadTimeout(7000);
            request.setUseCaches(false);
            request.setInstanceFollowRedirects(false);
            request.setRequestMethod("POST");
            request.setRequestProperty("Content-Type", "application/octet-stream");
            request.setRequestProperty("Accept-Encoding", "identity");
            if (token != null) request.setRequestProperty("X-TV-Token", token);
            request.setDoOutput(true);
            request.setFixedLengthStreamingMode(0);
            request.getOutputStream().close();
            int status = request.getResponseCode();
            if (status == 410) throw new Expired();
            if (status == 204 && token != null) return null;
            if (status != 200) throw new IOException();
            if (limit == 0) return null;
            int expected = request.getContentLength();
            if (expected > limit) throw new BadPhoto();
            long end = SystemClock.elapsedRealtime() + 15000;
            try (InputStream in = request.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream(expected > 0 ? expected : 4096);
                byte[] buffer = new byte[16384];
                for (int n; (n = in.read(buffer)) != -1;) {
                    if (SystemClock.elapsedRealtime() > end) throw new IOException();
                    if (out.size() + n > limit) throw new BadPhoto();
                    out.write(buffer, 0, n);
                }
                if (expected >= 0 && out.size() != expected) throw new BadPhoto();
                return out.toByteArray();
            }
        } finally {
            request.disconnect();
        }
    }

    static List<byte[]> decrypt(byte[] encrypted, byte[] key) throws IOException, GeneralSecurityException {
        if (key.length != 32 || encrypted.length > MAX_PACKET || encrypted.length < IV_LENGTH + 17)
            throw new BadPhoto();
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"),
                new GCMParameterSpec(128, encrypted, 0, IV_LENGTH));
        byte[] clear = cipher.doFinal(encrypted, IV_LENGTH, encrypted.length - IV_LENGTH);
        try {
            ByteBuffer packet = ByteBuffer.wrap(clear);
            int count = packet.get() & 255;
            if (count < 1 || count > 6) throw new BadPhoto();
            List<byte[]> photos = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                if (packet.remaining() < 4) throw new BadPhoto();
                int length = packet.getInt();
                if (length < 4 || length > packet.remaining()) throw new BadPhoto();
                byte[] jpeg = new byte[length];
                packet.get(jpeg);
                if (jpeg[0] != (byte)0xff || jpeg[1] != (byte)0xd8 ||
                        jpeg[length - 2] != (byte)0xff || jpeg[length - 1] != (byte)0xd9) throw new BadPhoto();
                photos.add(jpeg);
            }
            if (packet.hasRemaining()) throw new BadPhoto();
            return photos;
        } finally {
            Arrays.fill(clear, (byte) 0);
        }
    }

    static Bitmap preview(byte[] jpeg) throws BadPhoto {
        BitmapFactory.Options info = new BitmapFactory.Options();
        info.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length, info);
        if (!"image/jpeg".equals(info.outMimeType) || info.outWidth != 1280 || info.outHeight != 720)
            throw new BadPhoto();
        info.inJustDecodeBounds = false;
        info.inSampleSize = 2;
        Bitmap bitmap = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length, info);
        if (bitmap == null) throw new BadPhoto();
        return bitmap;
    }
}
