package com.tvstyle.app;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.os.PowerManager;
import android.util.Log;
import android.provider.OpenableColumns;
import android.database.MatrixCursor;
import java.io.FileNotFoundException;
import java.io.IOException;

public final class ImageProvider extends ContentProvider {
    static final Uri IMAGE = Uri.parse("content://com.tvstyle.app.images/weather.jpg");
    private Handler main;
    public boolean onCreate() {
        main = new Handler(Looper.getMainLooper());
        return true;
    }

    // Only reading a clock frame arms the next tick. Use the same queue as
    // forecast updates so they cannot both announce the same minute.
    private final Runnable tick = () -> {
        Context c = getContext();
        PowerManager power = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
        if (power == null || !power.isInteractive() || !Config.read(c).hasClock()) return;
        try {
            WallpaperExport.request(c, WallpaperExport.DATA_CHANGED);
        } catch (RuntimeException error) {
            Log.w("TVStyle", "Không gửi được yêu cầu làm mới đồng hồ", error);
        }
    };

    private synchronized void afterRead(boolean clock) {
        main.removeCallbacks(tick);
        if (clock) main.postDelayed(tick, WallpaperExport.nextTick(WallpaperExport.MINUTE));
    }
    public String getType(Uri uri) { return "/weather.jpg".equals(uri.getPath()) ? "image/jpeg" : null; }
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (!"r".equals(mode) || getType(uri) == null) throw new FileNotFoundException();
        Context c = getContext();
        Appearance style = Config.read(c);
        // Projectivy may reuse a previously granted URI instead of asking the
        // service for another one. The provider always serves the latest file.
        if ((style.hasClock() || style.hasHourly()) && Looper.myLooper() != Looper.getMainLooper()) {
            String key = uri.getQueryParameter("v");
            try {
                if (key == null || !WallpaperExport.current(c, key)) WallpaperExport.ensure(c);
            } catch (IOException | RuntimeException error) {
                Log.w("TVStyle", "Dùng hình nền đã lưu gần nhất", error);
            }
        }
        ParcelFileDescriptor fd = ParcelFileDescriptor.open(Weather.image(c), ParcelFileDescriptor.MODE_READ_ONLY);
        afterRead(style.hasClock());
        return fd;
    }
    public Cursor query(Uri u, String[] projection, String s, String[] args, String order) {
        if (getType(u) == null) return null;
        String[] columns = projection != null ? projection : new String[] {OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        MatrixCursor cursor = new MatrixCursor(columns, 1);
        Object[] row = new Object[columns.length];
        for (int i=0;i<columns.length;i++) {
            if (OpenableColumns.DISPLAY_NAME.equals(columns[i])) row[i] = "weather.jpg";
            if (OpenableColumns.SIZE.equals(columns[i])) row[i] = Weather.image(getContext()).length();
        }
        cursor.addRow(row);
        return cursor;
    }
    public Uri insert(Uri u, ContentValues values) { throw new UnsupportedOperationException(); }
    public int update(Uri u, ContentValues values, String s, String[] a) { throw new UnsupportedOperationException(); }
    public int delete(Uri u, String s, String[] a) { throw new UnsupportedOperationException(); }
}
