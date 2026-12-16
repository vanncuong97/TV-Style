package com.tvstyle.app;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import android.provider.MediaStore;
import android.provider.MediaStore.MediaColumns;
import android.text.TextUtils;
import android.util.Size;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;


final class TvGallery {
    interface Choice { void pick(Uri uri); }

    static final class Entry {
        final Uri uri;
        final String name;
        Entry(Uri uri, String name) { this.uri = uri; this.name = name; }
    }

    static List<Entry> loadAll(Context context, boolean readLibrary, boolean fullAccess) {
        Photos photos = new Photos();
        for (Uri uri : DownloadPhotos.list(context)) {
            photos.addReceived(uri);
        }
        int previous = 0;
        for (Uri uri : PhoneAlbum.legacyPhotos(context)) {
            photos.add(uri, "Từ điện thoại trước đây · " + (++previous));
        }
        File web = Config.webPhoto(context);
        if (web.isFile()) photos.add(Uri.fromFile(web), "Ảnh nền từ web");
        if (readLibrary) photos.addLibrary(context.getContentResolver());
        try {
            List<File> files = PhotoFolders.scan(folders(context, fullAccess));
            if (fullAccess && !files.isEmpty()) photos.matchDownloads(context.getContentResolver());
            for (File file : files) photos.add(Uri.fromFile(file), file.getName());
        } catch (RuntimeException unavailable) {
            // A removable volume can disappear while scanning. Keep the other sources usable.
        }
        File saved = Config.photo(context);
        if (saved.isFile() && (photos.items.isEmpty()
                || Config.read(context).get(Appearance.Item.THEME) != Appearance.LOCAL)) {
            photos.add(Uri.fromFile(saved), "Ảnh nền đã lưu");
        }
        return photos.items;
    }

    private static final class Photos {
        final List<Entry> items = new ArrayList<>();
        final Set<Uri> known = new HashSet<>();
        // Downloads and Images refer to the same media row by volume and ID.
        final Map<Long, Uri> primaryDownloads = new HashMap<>();

        void add(Uri uri, String name) {
            if (known.add(uri)) items.add(new Entry(uri, name));
        }

        void addReceived(Uri uri) {
            if (ContentResolver.SCHEME_CONTENT.equals(uri.getScheme())) {
                primaryDownloads.put(ContentUris.parseId(uri), uri);
            }
            add(uri, "Từ điện thoại · " + (items.size() + 1));
        }

        void addLibrary(ContentResolver resolver) {
            String[] columns = Build.VERSION.SDK_INT >= 29
                    ? new String[]{MediaColumns._ID, MediaColumns.DISPLAY_NAME, MediaColumns.DATA, MediaColumns.VOLUME_NAME}
                    : new String[]{MediaColumns._ID, MediaColumns.DISPLAY_NAME, MediaColumns.DATA};
            try {
                readRows(resolver, columns);
            } catch (RuntimeException unavailable) {
                // Some TV providers expose only the minimal image projection.
                try {
                    readRows(resolver, new String[]{MediaColumns._ID, MediaColumns.DISPLAY_NAME});
                } catch (RuntimeException denied) {
                    // Access may have changed since the dialog opened.
                }
            }
        }

        private void readRows(ContentResolver resolver, String[] columns) {
            Uri collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
            String sort = MediaColumns.DATE_ADDED + " DESC, " + MediaColumns._ID + " DESC";
            try (Cursor cursor = resolver.query(collection, columns, null, null, sort)) {
                if (cursor == null) return;
                int path = cursor.getColumnIndex(MediaColumns.DATA);
                int volume = cursor.getColumnIndex(MediaColumns.VOLUME_NAME);
                while (cursor.moveToNext()) {
                    long id = cursor.getLong(0);
                    String name = cursor.getString(1);
                    String location = path < 0 ? null : cursor.getString(path);
                    String storage = volume < 0 ? null : cursor.getString(volume);
                    boolean primary = storage == null || MediaStore.VOLUME_EXTERNAL_PRIMARY.equals(storage);
                    boolean received = primary && primaryDownloads.containsKey(id);
                    if (received && !TextUtils.isEmpty(location)) primaryDownloads.remove(id);
                    // Keep a path alias for the raw-folder scan, including rows already shown as downloads.
                    if (!TextUtils.isEmpty(location) && !known.add(Uri.fromFile(new File(location)))) continue;
                    if (received) continue;
                    Uri source = Build.VERSION.SDK_INT >= 29 && !TextUtils.isEmpty(storage)
                            ? MediaStore.Images.Media.getContentUri(storage) : collection;
                    String label = TextUtils.isEmpty(name) ? "Ảnh " + (items.size() + 1) : name;
                    add(ContentUris.withAppendedId(source, id), label);
                }
            }
        }

        void matchDownloads(ContentResolver resolver) {
            // A newly saved JPEG may not yet have appeared in the Images collection.
            for (Uri uri : primaryDownloads.values()) {
                try (Cursor cursor = resolver.query(uri, new String[]{MediaColumns.DATA}, null, null, null)) {
                    if (cursor == null || !cursor.moveToFirst()) continue;
                    String path = cursor.getString(0);
                    if (!TextUtils.isEmpty(path)) known.add(Uri.fromFile(new File(path)));
                } catch (RuntimeException unavailable) {
                    // The item may have been moved or deleted since listing.
                }
            }
        }
    }

    private static List<File> folders(Context context, boolean fullAccess) {
        List<File> roots = new ArrayList<>();
        File own = context.getExternalFilesDir("Wallpapers");
        if (own != null) roots.add(own);
        if (fullAccess) {
            String[] folders = {Environment.DIRECTORY_PICTURES, Environment.DIRECTORY_DCIM,
                    Environment.DIRECTORY_DOWNLOADS};
            for (String name : folders) roots.add(Environment.getExternalStoragePublicDirectory(name));
            if (Build.VERSION.SDK_INT >= 30) {
                StorageManager storage = context.getSystemService(StorageManager.class);
                if (storage != null) for (StorageVolume volume : storage.getStorageVolumes()) {
                    File root = volume.getDirectory();
                    if (root != null && !volume.isPrimary()) {
                        // Try the root (for photos copied directly to USB), but only if Android allows it.
                        roots.add(root);
                    }
                }
            }
        }
        return roots;
    }

    static Bitmap thumbnail(Context app, Uri uri) {
        ContentResolver resolver = app.getContentResolver();
        if (Build.VERSION.SDK_INT >= 29 && ContentResolver.SCHEME_CONTENT.equals(uri.getScheme())) {
            try { return resolver.loadThumbnail(uri, new Size(360, 203), null); }
            catch (IOException | RuntimeException ignored) { }
        }
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            try (InputStream in = resolver.openInputStream(uri)) { BitmapFactory.decodeStream(in,null,o); }
            int dim = Math.max(o.outWidth, o.outHeight);
            if (dim < 1 || dim > 32000) return null;
            int sample = 1;
            while (dim / sample > 400) sample *= 2;
            o.inSampleSize = sample; o.inJustDecodeBounds = false;
            Bitmap raw;
            try (InputStream in = resolver.openInputStream(uri)) { raw = BitmapFactory.decodeStream(in,null,o); }
            if (raw == null) return null;
            Bitmap upright = PhotoImport.orient(app, uri, raw);
            if (raw != upright) raw.recycle();
            return upright;
        } catch (IOException | RuntimeException ignored) { return null; }
    }
}
