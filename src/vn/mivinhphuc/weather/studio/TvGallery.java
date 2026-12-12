package vn.mivinhphuc.weather.studio;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.content.pm.PackageManager;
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
import android.util.LruCache;
import android.util.Size;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static vn.mivinhphuc.weather.studio.PhotoDialogUi.dp;

final class TvGallery {
    interface Choice { void pick(Uri uri); }
    private static final ExecutorService IO = Executors.newFixedThreadPool(2);

    private static final class Entry {
        final Uri uri;
        final String name;
        Entry(Uri uri, String name) { this.uri = uri; this.name = name; }
    }

    static void open(Activity activity, Choice choice, Runnable reselect, boolean readLibrary, boolean fullAccess) {
        int inset = dp(activity, 24);
        TextView title = PhotoDialogUi.heading(activity, "Ảnh có trong TV");
        title.setPadding(inset, dp(activity, 18), inset, 0);
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(inset, dp(activity, 4), inset, dp(activity, 8));
        TextView hint = new TextView(activity);
        hint.setTextSize(16);
        hint.setTextColor(PhotoDialogUi.SECONDARY);
        hint.setPadding(0, 0, 0, dp(activity, 16));
        body.addView(hint, new LinearLayout.LayoutParams(-1, -2));

        GridView grid = new GridView(activity);
        grid.setNumColumns(3);
        grid.setHorizontalSpacing(dp(activity, 12));
        grid.setVerticalSpacing(dp(activity, 12));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setSelector(android.R.color.transparent);
        grid.setVerticalFadingEdgeEnabled(false);
        grid.setFocusable(true);
        grid.setVisibility(View.GONE);
        body.addView(grid, new LinearLayout.LayoutParams(-1, -2));
        AlertDialog.Builder b = new AlertDialog.Builder(activity)
                .setTitle(title.getText()).setCustomTitle(title).setView(body)
                .setNegativeButton("Đóng", null);
        if (reselect != null) b.setPositiveButton("Cho phép xem ảnh", (dialog, which) -> reselect.run());
        AlertDialog dialog = b.show();
        Window window = dialog.getWindow();
        if (window != null) {
            int width = Math.round(activity.getResources().getDisplayMetrics().widthPixels * 0.88f);
            window.setBackgroundDrawable(PhotoDialogUi.rounded(activity, PhotoDialogUi.PANEL));
            window.setDimAmount(0.72f);
            window.setLayout(Math.min(dp(activity, 800), width), ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        PhotoDialogUi.button(dialog.getButton(AlertDialog.BUTTON_NEGATIVE));
        if (reselect != null) {
            Button permission = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            PhotoDialogUi.button(permission);
            if (permission.getLayoutParams() instanceof ViewGroup.MarginLayoutParams) {
                ((ViewGroup.MarginLayoutParams) permission.getLayoutParams()).setMarginStart(dp(activity, 10));
            }
        }

        grid.setOnItemClickListener((parent, view, index, id) -> {
            Entry selected = (Entry) parent.getItemAtPosition(index);
            dialog.dismiss();
            choice.pick(selected.uri);
        });
        loadGrid(activity, dialog, grid, hint, readLibrary, fullAccess);
        // The user can change the selected photos in Settings while this dialog is open.
        body.getViewTreeObserver().addOnWindowFocusChangeListener(focused -> {
            if (!focused) {
                grid.setTag(null);
                grid.setAdapter(null);
                grid.setVisibility(View.GONE);
            } else if (dialog.isShowing() && grid.getTag() == null) {
                boolean full = granted(activity, Build.VERSION.SDK_INT >= 33
                        ? Manifest.permission.READ_MEDIA_IMAGES : Manifest.permission.READ_EXTERNAL_STORAGE);
                boolean partial = Build.VERSION.SDK_INT >= 34
                        && granted(activity, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED);
                loadGrid(activity, dialog, grid, hint, full || partial, full);
            }
        });
    }

    private static boolean granted(Activity activity, String permission) {
        return activity.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }

    private static void loadGrid(Activity activity, AlertDialog dialog, GridView grid, TextView hint,
            boolean readLibrary, boolean fullAccess) {
        Button permission = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        if (permission != null && !TextUtils.isEmpty(permission.getText())) {
            permission.setVisibility(fullAccess ? View.GONE : View.VISIBLE);
            permission.setText(readLibrary ? "Đổi ảnh được phép" : "Cho phép xem ảnh");
        }
        hint.setText("Đang tìm ảnh trên TV…");
        Object request = new Object();
        grid.setTag(request);
        IO.execute(() -> {
            List<Entry> images = loadAll(activity, readLibrary, fullAccess);
            activity.runOnUiThread(() -> {
                if (!dialog.isShowing() || activity.isDestroyed() || grid.getTag() != request) return;
                if (images.isEmpty()) {
                    hint.setText(!readLibrary
                            ? "Chưa có ảnh đã nhận. Chọn “Cho phép xem ảnh” để xem thêm ảnh trên TV."
                            : "Chưa thấy ảnh. Hãy gửi ảnh từ điện thoại hoặc chép ảnh vào Pictures trên TV.");
                    return;
                }
                hint.setText("Dùng phím mũi tên để chọn ảnh rồi nhấn OK.");
                // Show whole rows so the focus ring and caption always fit on short TV screens.
                int available = activity.getResources().getDisplayMetrics().heightPixels - dp(activity, 188);
                boolean twoRows = images.size() > 3 && available >= dp(activity, 248);
                int gap = grid.getVerticalSpacing();
                int rowHeight = twoRows ? (available - gap) / 2 : available;
                int tileHeight = Math.max(dp(activity, 96), Math.min(dp(activity, 154), rowHeight));
                grid.getLayoutParams().height = twoRows ? 2 * tileHeight + gap : tileHeight;
                grid.setVisibility(View.VISIBLE);
                grid.setAdapter(new GalleryAdapter(activity, images, tileHeight));
                grid.requestFocus();
                grid.setSelection(0);
            });
        });
    }

    private static List<Entry> loadAll(Context context, boolean readLibrary, boolean fullAccess) {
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

    private static final class Tile extends LinearLayout {
        final ImageView image;
        final TextView label;

        Tile(Activity activity, int height) {
            super(activity);
            setOrientation(VERTICAL);
            setLayoutParams(new GridView.LayoutParams(-1, height));
            setFocusable(false);
            image = new ImageView(activity);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setBackground(PhotoDialogUi.rounded(activity, PhotoDialogUi.BACKDROP));
            image.setClipToOutline(true);
            addView(image, new LinearLayout.LayoutParams(-1, 0, 1));
            label = new TextView(activity);
            label.setDuplicateParentStateEnabled(true);
            label.setSingleLine(true);
            label.setEllipsize(TextUtils.TruncateAt.END);
            label.setGravity(Gravity.CENTER);
            label.setTextSize(14);
            int gap = dp(activity, 5);
            label.setPadding(gap, gap, gap, 0);
            addView(label, new LinearLayout.LayoutParams(-1, -2));
            PhotoDialogUi.highlight(this, label, android.R.attr.state_selected);
            setPadding(gap, gap, gap, gap);
        }
    }

    private static final class GalleryAdapter extends BaseAdapter {
        private final Activity activity;
        private final List<Entry> images;
        private final int tileHeight;
        private final LruCache<Uri, Bitmap> cache = new LruCache<Uri, Bitmap>(6 * 1024 * 1024) {
            @Override protected int sizeOf(Uri key, Bitmap bitmap) { return bitmap.getByteCount(); }
        };
        GalleryAdapter(Activity activity, List<Entry> images, int tileHeight) {
            this.activity = activity;
            this.images = images;
            this.tileHeight = tileHeight;
        }
        public int getCount() { return images.size(); }
        public Entry getItem(int index) { return images.get(index); }
        public long getItemId(int index) { return index; }
        public View getView(int index, View convertView, ViewGroup parent) {
            Tile tile = convertView instanceof Tile ? (Tile)convertView : new Tile(activity, tileHeight);
            Entry item = images.get(index);
            tile.setTag(item.uri);
            tile.setContentDescription(item.name);
            tile.label.setText(item.name);
            Bitmap cached = cache.get(item.uri);
            tile.image.setImageBitmap(cached);
            if (cached == null) {
                IO.execute(() -> {
                    if (activity.isDestroyed()) return;
                    Bitmap thumb = thumbnail(activity.getContentResolver(), item.uri);
                    if (thumb == null) return;
                    cache.put(item.uri, thumb);
                    activity.runOnUiThread(() -> {
                        if (!activity.isDestroyed() && item.uri.equals(tile.getTag())) tile.image.setImageBitmap(thumb);
                    });
                });
            }
            return tile;
        }
    }

    private static Bitmap thumbnail(ContentResolver resolver, Uri uri) {
        if (Build.VERSION.SDK_INT >= 29 && ContentResolver.SCHEME_CONTENT.equals(uri.getScheme())) {
            try { return resolver.loadThumbnail(uri, new Size(256, 144), null); }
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
            try (InputStream in = resolver.openInputStream(uri)) { return BitmapFactory.decodeStream(in,null,o); }
        } catch (IOException | RuntimeException ignored) { return null; }
    }
}
