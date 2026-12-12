package vn.mivinhphuc.weather.studio;

import android.Manifest;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.provider.MediaStore.MediaColumns;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Public copies of JPEGs already checked by PhotoRelay and approved on the TV. */
final class DownloadPhotos {
    private static final String FOLDER = "TV Style";
    private static final String PATH = Environment.DIRECTORY_DOWNLOADS + "/" + FOLDER + "/";
    private static final String PREFIX = "TVStyle_";
    private static final String JPEG = "image/jpeg";

    static boolean needsWritePermission(Context context) {
        return Build.VERSION.SDK_INT < 29 && context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED;
    }

    static synchronized void save(Context context, List<byte[]> photos) throws IOException {
        if (photos == null || photos.isEmpty() || photos.size() > 6)
            throw new IOException("Mỗi lần chỉ lưu từ 1 đến 6 ảnh.");
        for (byte[] jpeg : photos) {
            if (jpeg == null || jpeg.length == 0) throw new IOException("Ảnh trống.");
        }
        if (needsWritePermission(context)) throw new IOException("Cần cấp quyền lưu ảnh trên TV.");
        String prefix = PREFIX + System.currentTimeMillis() + "_" + UUID.randomUUID() + "_";
        try {
            if (Build.VERSION.SDK_INT >= 29) saveDownloads(context.getContentResolver(), photos, prefix);
            else saveFiles(context, photos, prefix);
        } catch (RuntimeException error) {
            throw new IOException("Không lưu được ảnh vào thư mục Download/TV Style.", error);
        }
    }

    private static void saveDownloads(ContentResolver resolver, List<byte[]> photos, String prefix)
            throws IOException {
        Uri collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
        List<Uri> created = new ArrayList<>(photos.size());
        try {
            for (byte[] jpeg : photos) {
                ContentValues values = new ContentValues();
                values.put(MediaColumns.DISPLAY_NAME, prefix + (created.size() + 1) + ".jpg");
                values.put(MediaColumns.RELATIVE_PATH, PATH);
                values.put(MediaColumns.MIME_TYPE, JPEG);
                values.put(MediaColumns.IS_PENDING, 1);
                Uri row = resolver.insert(collection, values);
                if (row == null) throw new IOException("Không tạo được tệp ảnh.");
                created.add(row);
                try (OutputStream stream = resolver.openOutputStream(row, "w")) {
                    if (stream == null) throw new IOException("Không mở được tệp để ghi ảnh.");
                    stream.write(jpeg);
                }
            }
            // Keep the entire batch pending until every stream has closed successfully.
            ContentValues publish = new ContentValues();
            publish.put(MediaColumns.IS_PENDING, 0);
            for (Uri row : created) {
                if (resolver.update(row, publish, null, null) != 1)
                    throw new IOException("Không hoàn tất được việc lưu ảnh.");
            }
        } catch (IOException | RuntimeException failure) {
            for (Uri row : created) {
                try { resolver.delete(row, null, null); }
                catch (RuntimeException cleanup) { failure.addSuppressed(cleanup); }
            }
            throw failure;
        }
    }

    private static File legacyFolder() throws IOException {
        File downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        File target = new File(downloads.getCanonicalFile(), FOLDER);
        if (!target.equals(target.getCanonicalFile())) throw new IOException("Thư mục ảnh không hợp lệ.");
        return target;
    }

    private static void saveFiles(Context context, List<byte[]> photos, String prefix) throws IOException {
        File folder = legacyFolder();
        if (!folder.isDirectory() && !folder.mkdirs()) throw new IOException("Không tạo được thư mục ảnh.");
        List<File> created = new ArrayList<>(photos.size());
        try {
            for (byte[] jpeg : photos) {
                File file = new File(folder, prefix + (created.size() + 1) + ".jpg");
                if (!file.createNewFile()) throw new IOException("Tên ảnh đã tồn tại.");
                created.add(file);
                try (FileOutputStream stream = new FileOutputStream(file)) {
                    stream.write(jpeg);
                    stream.getFD().sync();
                }
            }
        } catch (IOException | RuntimeException failure) {
            for (File file : created) {
                try { file.delete(); }
                catch (SecurityException cleanup) { failure.addSuppressed(cleanup); }
            }
            throw failure;
        }
        String[] paths = new String[created.size()];
        for (int i = 0; i < paths.length; i++) paths[i] = created.get(i).getAbsolutePath();
        try { MediaScannerConnection.scanFile(context, paths, null, null); }
        catch (RuntimeException ignored) { /* The TV can still read the completed files directly. */ }
    }

    static synchronized List<Uri> list(Context context) {
        try {
            if (Build.VERSION.SDK_INT < 29) return listFiles();
            List<Uri> downloads = query(context, MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY));
            if (!downloads.isEmpty()) return downloads;
            // Some TV media providers index downloaded JPEGs only in the images collection.
            return query(context, MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY));
        } catch (IOException | RuntimeException unavailable) {
            return Collections.emptyList();
        }
    }

    private static List<Uri> query(Context context, Uri collection) {
        String filter = MediaColumns.RELATIVE_PATH + " = ? AND " + MediaColumns.OWNER_PACKAGE_NAME
                + " = ? AND " + MediaColumns.IS_PENDING + " = 0 AND " + MediaColumns.MIME_TYPE + " = ?";
        String[] args = {PATH, context.getPackageName(), JPEG};
        String[] columns = {MediaColumns._ID, MediaColumns.DISPLAY_NAME};
        String sort = MediaColumns.DATE_ADDED + " DESC, " + MediaColumns._ID + " DESC";
        List<Uri> result = new ArrayList<>();
        try (Cursor cursor = context.getContentResolver().query(collection, columns, filter, args, sort)) {
            if (cursor == null) return result;
            while (cursor.moveToNext()) {
                String name = cursor.getString(1);
                if (isDownload(name)) result.add(ContentUris.withAppendedId(collection, cursor.getLong(0)));
            }
        } catch (RuntimeException unavailable) {
            return Collections.emptyList();
        }
        return result;
    }

    private static boolean isDownload(String name) {
        return name != null && name.startsWith(PREFIX) && name.endsWith(".jpg");
    }

    private static List<Uri> listFiles() throws IOException {
        File folder = legacyFolder();
        File[] entries = folder.listFiles();
        if (entries == null) return Collections.emptyList();
        List<File> files = new ArrayList<>();
        for (File file : entries) {
            if (isDownload(file.getName()) && file.isFile() && file.canRead()
                    && file.equals(file.getCanonicalFile())) files.add(file);
        }
        Collections.sort(files, (first, second) -> {
            int byTime = Long.compare(second.lastModified(), first.lastModified());
            return byTime != 0 ? byTime : second.getName().compareTo(first.getName());
        });
        List<Uri> result = new ArrayList<>(files.size());
        for (File file : files) result.add(Uri.fromFile(file));
        return result;
    }
}
