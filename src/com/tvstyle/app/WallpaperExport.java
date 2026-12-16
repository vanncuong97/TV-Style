package com.tvstyle.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.util.Base64;
import android.util.Log;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The editor, forecast worker and Projectivy share a single completed JPEG. */
final class WallpaperExport {
    static final int PREFS_CHANGED = 1, DATA_CHANGED = 2;
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    private static final Object QUEUE = new Object();
    private static final Object RENDER = new Object();
    private static int pending;
    private static boolean running;
    // Guarded by RENDER. The input revision stays private. Only an image digest
    // goes into Projectivy's URI, never a timestamp from a successful HTTP request.
    private static String readyRevision, readyKey, deliveredKey;

    private WallpaperExport() {}

    // Align to the actual time boundary, without polling on every animation frame.
    static final long MINUTE = 60_000L, HOUR = 60 * MINUTE;
    static long nextTick(long interval) {
        return interval - System.currentTimeMillis() % interval + 80;
    }

    // This path runs on remote-control input. Never wait here for a bitmap or a Binder call.
    static void request(Context context, int reason) {
        Context app = context.getApplicationContext();
        synchronized (QUEUE) {
            if (pending != PREFS_CHANGED) pending = reason;
            if (running) return;
            running = true;
            WORKER.execute(() -> drain(app));
        }
    }

    private static void drain(Context app) {
        int reason = 0;
        for (;;) {
            synchronized (QUEUE) {
                if (pending == 0) {
                    running = false;
                    return;
                }
                if (reason != PREFS_CHANGED) reason = pending;
                pending = 0;
            }
            try {
                synchronized (RENDER) {
                    String key = prepare(app);
                    synchronized (QUEUE) {
                        // Include pending changes before announcing a completed image.
                        if (pending != 0) continue;
                    }
                    if (reason == PREFS_CHANGED || !key.equals(deliveredKey)) {
                        Weather.publish(app, reason);
                        deliveredKey = key;
                    }
                }
            } catch (IOException | RuntimeException error) {
                // Keep the last complete image. The next launcher request can try again.
                Log.w("TVStyle", "Không thể chuẩn bị hình nền", error);
            }
            reason = 0;
        }
    }

    // The launcher can pull the new URI before the forecast worker drains.
    // In that case it already knows about this frame. Never wait for RENDER
    // while holding Weather.class, the short-lived settings lock.
    static String ensure(Context context) throws IOException {
        synchronized (RENDER) {
            deliveredKey = prepare(context);
            return deliveredKey;
        }
    }

    static boolean current(Context context, String key) {
        synchronized (RENDER) {
            return key != null && key.equals(readyKey) && Weather.image(context).length() > 0
                    && readyRevision != null && readyRevision.equals(snapshot(context).revision);
        }
    }

    private static Snapshot snapshot(Context context) {
        synchronized (Weather.class) {
            return new Snapshot(context);
        }
    }

    private static String prepare(Context context) throws IOException {
        File file = Weather.image(context);
        // Recover the last complete image once after a process restart.
        if (readyKey == null && file.length() > 0) {
            MessageDigest hash = sha256();
            try (FileInputStream in = new FileInputStream(file)) {
                byte[] buffer = new byte[32768];
                for (int n; (n = in.read(buffer)) != -1;) hash.update(buffer, 0, n);
                deliveredKey = readyKey = imageKey(hash);
            } catch (IOException unavailable) {
                // Attempt a fresh render if the old cache is unreadable.
            }
        }
        for (;;) {
            Snapshot state = snapshot(context);
            if (state.revision.equals(readyRevision) && file.length() > 0) return readyKey;
            String key = render(context, state, file);
            if (key == null) continue; // settings changed during drawing
            readyRevision = state.revision;
            readyKey = key;
            return key;
        }
    }

    private static MessageDigest sha256() {
        try { return MessageDigest.getInstance("SHA-256"); }
        catch (NoSuchAlgorithmException impossible) { throw new AssertionError(impossible); }
    }

    private static String imageKey(MessageDigest hash) {
        return "v220-" + Base64.encodeToString(hash.digest(),
                Base64.NO_WRAP | Base64.URL_SAFE | Base64.NO_PADDING);
    }

    // Hash while encoding, without a second 4K bitmap. A hidden forecast value
    // may have changed even though the final image is identical. Keep its inode
    // and URI. On a visible change, atomically replace only a complete JPEG.
    private static String render(Context c, Snapshot state, File output) throws IOException {
        File stage = new File(c.getFilesDir(), "background.jpg.part");
        Bitmap bitmap = Card.draw(c, state.data);
        try {
            if (!state.revision.equals(snapshot(c).revision)) return null;
            String key;
            MessageDigest hash = sha256();
            try (FileOutputStream stream = new FileOutputStream(stage);
                 DigestOutputStream encoded = new DigestOutputStream(stream, hash)) {
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 98, encoded))
                    throw new IOException("JPEG");
                encoded.flush();
                key = imageKey(hash);
                if (key.equals(readyKey) && output.length() == stage.length()
                        && output.length() > 0)
                    return state.revision.equals(snapshot(c).revision) ? key : null;
                stream.getFD().sync();
            }
            synchronized (Weather.class) {
                if (!state.revision.equals(new Snapshot(c).revision)) return null;
                if (!stage.renameTo(output)) throw new IOException("Không lưu được hình nền");
            }
            return key;
        } finally {
            bitmap.recycle();
            if (stage.isFile()) stage.delete();
        }
    }

    // First filter: compare the rounded readings used by the renderer, excluding
    // fetch time. The old-data warning is a visual change in its own right.
    private static String forecast(Appearance style, Weather.Data d) {
        if (d == null) return "none";
        StringBuilder b = new StringBuilder(128);
        b.append(d.temperature).append('/').append(d.code).append('/').append(d.isDay)
                .append('/').append(d.stale());
        // Two-column calendar shows only today's temperature, condition and icon.
        if (style.widget() == 4) return b.toString();
        b.append('/').append(d.humidity).append('/').append(d.range).append('/').append(d.rain)
                .append('/').append(d.wind).append('/').append(d.direction).append('/').append(d.next.length);
        for (Weather.Day day : d.days)
            b.append('|').append(day.label).append('/').append(day.range).append('/').append(day.code)
                    .append('/').append(day.rain);
        for (Weather.Hour hour : d.hours)
            b.append(':').append(hour.hour).append('/').append(hour.temp).append('/').append(hour.code)
                    .append('/').append(hour.rain).append('/').append(hour.isDay);
        return b.toString();
    }

    private static final class Snapshot {
        final String revision;
        final Weather.Data data;

        Snapshot(Context c) {
            Appearance style = Config.read(c);
            data = style.weather() ? Weather.cached(c) : null;
            String album = style.get(Appearance.Item.THEME) == Appearance.PHONE
                    ? "-" + Uri.encode(PhoneAlbum.key(c)) : "";
            long now = System.currentTimeMillis();
            // A static wallpaper, an hourly forecast, and a clock have different lifetimes.
            long slot = style.hasClock() ? now / MINUTE
                    : style.hasHourly() ? now / HOUR : VietnameseDates.local(now).key();
            revision = forecast(style, data) + "-" + Config.stamp(c) + "-" + WeatherPlace.stamp(c)
                    + "-" + slot + album;
        }
    }
}
