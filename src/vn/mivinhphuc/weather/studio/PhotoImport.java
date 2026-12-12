package vn.mivinhphuc.weather.studio;
import android.content.Context;
import android.graphics.*;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.system.ErrnoException;
import android.system.Os;
import java.io.*;

final class PhotoImport {
    static void save(Context c, Uri uri) throws IOException {
        save(c, uri, Config.photo(c));
    }
    static synchronized void save(Context c, Uri uri, File destination) throws IOException {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        try (InputStream in = open(c, uri)) { BitmapFactory.decodeStream(in, null, o); }
        int large = Math.max(o.outWidth, o.outHeight);
        if (o.outWidth < 1 || o.outHeight < 1 || large > 32000)
            throw new IOException("Ảnh không đọc được hoặc quá lớn");
        int s = 1;
        // Bound peak memory on TV devices, including a second bitmap for EXIF rotation.
        while (large / s > 2560 || (long) o.outWidth * o.outHeight / (s * s) > 3_500_000L) s *= 2;
        o.inJustDecodeBounds = false;
        o.inSampleSize = s;
        Bitmap bmp;
        try (InputStream in = open(c, uri)) { bmp = BitmapFactory.decodeStream(in, null, o); }
        if (bmp == null) throw new IOException("Không đọc được ảnh");
        Bitmap out = null;
        File staged = null;
        try {
            Bitmap oriented = orient(c, uri, bmp);
            if (oriented != bmp) { bmp.recycle(); bmp = oriented; }
            out = Bitmap.createBitmap(1280, 720, Bitmap.Config.ARGB_8888);
            float factor = Math.max(1280f / bmp.getWidth(), 720f / bmp.getHeight());
            float w = bmp.getWidth() * factor, h = bmp.getHeight() * factor;
            Canvas canvas = new Canvas(out); canvas.drawColor(Color.BLACK);
            canvas.drawBitmap(bmp, null, new RectF((1280-w)/2, (720-h)/2, (1280+w)/2, (720+h)/2),
                    new Paint(Paint.FILTER_BITMAP_FLAG));
            // Projectivy can request the previous wallpaper while this image is still being written.
            staged = File.createTempFile("wallpaper-", ".tmp", destination.getParentFile());
            try (FileOutputStream file = new FileOutputStream(staged)) {
                if (!out.compress(Bitmap.CompressFormat.JPEG, 90, file)) throw new IOException("Không lưu được ảnh");
                file.getFD().sync();
            }
            Os.rename(staged.getPath(), destination.getPath());
            staged = null;
        } catch (ErrnoException e) {
            throw new IOException("Không thay được hình nền", e);
        } finally {
            if (staged != null) staged.delete();
            bmp.recycle();
            if (out != null) out.recycle();
        }
    }
    private static InputStream open(Context c, Uri uri) throws IOException {
        InputStream in = c.getContentResolver().openInputStream(uri);
        if (in == null) throw new IOException("Không mở được ảnh");
        return in;
    }
    private static Bitmap orient(Context c, Uri uri, Bitmap bmp) {
        if (Build.VERSION.SDK_INT < 24) return bmp;
        try (InputStream in = open(c, uri)) {
            int value = new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1);
            Matrix m = new Matrix();
            switch (value) {
                case 2: m.setScale(-1, 1); break;
                case 3: m.setRotate(180); break;
                case 4: m.setScale(1, -1); break;
                case 5: m.setRotate(90); m.postScale(-1, 1); break;
                case 6: m.setRotate(90); break;
                case 7: m.setRotate(-90); m.postScale(-1, 1); break;
                case 8: m.setRotate(-90); break;
                default: return bmp;
            }
            return Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
        } catch (IOException | RuntimeException e) { return bmp; }
    }
}
