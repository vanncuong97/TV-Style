package vn.mivinhphuc.weather.studio;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import android.database.MatrixCursor;
import java.io.FileNotFoundException;

public final class ImageProvider extends ContentProvider {
    public boolean onCreate() { return true; }
    public String getType(Uri uri) { return "/weather.jpg".equals(uri.getPath()) ? "image/jpeg" : null; }
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (!"r".equals(mode) || getType(uri) == null) throw new FileNotFoundException();
        return ParcelFileDescriptor.open(Weather.image(getContext()), ParcelFileDescriptor.MODE_READ_ONLY);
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
