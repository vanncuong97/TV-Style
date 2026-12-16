package com.tvstyle.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.LruCache;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static com.tvstyle.app.MenuRow.*;
import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static android.view.KeyEvent.*;

/** Remote-first gallery. Browsing never changes the saved wallpaper. */
final class GalleryScreen {
    private static final ExecutorService TILES = Executors.newFixedThreadPool(2);
    private static final ExecutorService PREVIEWS = Executors.newSingleThreadExecutor();
    private static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private final Activity owner;
    private final Context app;
    private final TvGallery.Choice choice;
    private final Appearance style;
    private final AlertDialog dialog;
    private final FrameLayout page, content, applyHint;
    private final GridView grid;
    private final WallpaperView preview;
    private final TextView title, dimensions, count, message, unavailable, explanation;
    private final LinearLayout actions;
    private final Button receive, permission, close;
    private final View emptyArt, footerLine;
    private final float unit;
    private volatile int session;
    private Future<?> pendingPreview;
    private Uri selection;
    private int current, columns;
    private boolean paused, loading, failed, applyWhenReady;
    private int previewId;

    static void open(Activity owner, TvGallery.Choice pick, Runnable reselect, Runnable qr,
                     boolean library, boolean full) {
        new GalleryScreen(owner, pick, reselect, qr).show(library, full);
    }

    private GalleryScreen(Activity activity, TvGallery.Choice pick, Runnable reselect, Runnable qr) {
        owner = activity;
        app = owner.getApplicationContext();
        choice = pick;
        style = Config.read(owner);
        DisplayMetrics m = owner.getResources().getDisplayMetrics();
        unit = Math.min(m.widthPixels / 960f, m.heightPixels / 540f);
        dialog = new AlertDialog.Builder(owner, android.R.style.Theme_Material_NoActionBar_Fullscreen).create();
        dialog.setOwnerActivity(owner);
        dialog.setCanceledOnTouchOutside(false);
        page = new FrameLayout(owner);
        page.setBackgroundColor(BASE);
        put(page, new PhotoMark(owner), 36, 31, 32, 32);
        TextView heading = text("Ảnh có trên TV", 25, TEXT, true);
        heading.setLetterSpacing(-.02f);
        put(page, heading, 80, 22, 538, 50);
        count = text("", 17, MUTED, true);
        count.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        put(page, count, 654, 23, 270, 48);
        divider(84);

        content = new FrameLayout(owner);
        put(page, content, 0, 0, 960, 540);
        content.setVisibility(GONE);
        preview = new WallpaperView(owner);
        preview.setFramed(true);
        preview.setBackground(rounded(0xff22252b, 10));
        preview.setClipToOutline(true);
        put(content, preview, 36, 113, 464, 261);
        unavailable = text("", 15, MUTED, false);
        unavailable.setGravity(Gravity.CENTER);
        put(content, unavailable, 48, 220, 440, 48);
        title = text("", 17, TEXT, true);
        title.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        put(content, title, 36, 382, 325, 42);
        dimensions = text("", 14, MUTED, false);
        dimensions.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        put(content, dimensions, 365, 382, 135, 42);

        grid = new GridView(owner);
        grid.setId(View.generateViewId());
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setHorizontalSpacing(px(4));
        grid.setVerticalSpacing(px(5));
        grid.setSelector(android.R.color.transparent);
        grid.setVerticalFadingEdgeEnabled(false);
        grid.setVerticalScrollBarEnabled(false);
        grid.setOverScrollMode(View.OVER_SCROLL_NEVER);
        grid.setFocusable(true);
        grid.setOnItemClickListener((parent, v, i, id) -> {
            select(i);
            if (loading) applyWhenReady = true;
            else if (!failed) apply();
        });
        grid.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> parent, View view, int i, long id) {
                if (i >= 0 && i < grid.getCount() && !paused) select(i);
            }
            public void onNothingSelected(AdapterView<?> parent) {}
        });
        grid.setOnKeyListener(this::move);
        put(content, grid, 523, 108, 406, 271);
        TextView hint = text("Dùng phím mũi tên để chọn ảnh", 14, MUTED, false);
        hint.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        put(content, hint, 524, 382, 400, 42);
        applyHint = new FrameLayout(owner);
        put(content, applyHint, 36, 460, 160, 44);
        put(applyHint, key("OK"), 0, 8, 38, 28);
        put(applyHint, text("Đặt làm nền", 15, TEXT, false), 48, 0, 112, 44);
        grid.setOnFocusChangeListener((v, focused) -> {
            if (!focused) applyWhenReady = false;
            updateHint();
        });
        put(content, key("Back"), 204, 468, 51, 28);
        put(content, text("Quay lại", 15, TEXT, false), 265, 460, 100, 44);

        emptyArt = new TransferMark(owner);
        put(page, emptyArt, 422, 149, 116, 84);
        message = text("", 22, TEXT, true);
        message.setGravity(Gravity.CENTER);
        put(page, message, 70, 247, 820, 42);
        explanation = text("", 16, MUTED, false);
        explanation.setGravity(Gravity.CENTER);
        put(page, explanation, 32, 284, 896, 40);
        footerLine = divider(444);
        actions = new LinearLayout(owner);
        actions.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        put(page, actions, 370, 455, 554, 54);
        receive = button("Nhận ảnh từ điện thoại", qr);
        permission = button("Cho phép xem ảnh", reselect);
        close = button("Đóng", () -> {});
    }

    private int px(float size) { return Math.round(unit * size); }

    private void put(FrameLayout frame, View child, int x, int y, int w, int h) {
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(px(w), px(h));
        lp.leftMargin = px(x);
        lp.topMargin = px(y);
        frame.addView(child, lp);
    }

    private View divider(int y) {
        View line = new View(owner);
        line.setBackgroundColor(0xff303237);
        put(page, line, 36, y, 888, 1);
        return line;
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(px(radius));
        return d;
    }

    private TextView text(String label, int size, int color, boolean strong) {
        TextView v = new TextView(owner);
        v.setText(label);
        v.setTextSize(TypedValue.COMPLEX_UNIT_PX, size * unit);
        if (strong) v.setTypeface(MEDIUM);
        v.setTextColor(color);
        v.setIncludeFontPadding(false);
        v.setSingleLine(true);
        v.setEllipsize(TextUtils.TruncateAt.END);
        v.setGravity(Gravity.CENTER_VERTICAL);
        return v;
    }

    private TextView key(String label) {
        TextView v = text(label, 13, GOLD, true);
        v.setGravity(Gravity.CENTER);
        GradientDrawable border = rounded(0xff232428, 6);
        border.setStroke(Math.max(1, px(1)), 0xff525253);
        v.setBackground(border);
        return v;
    }

    private Button button(String label, Runnable command) {
        Button button = new Button(owner);
        PhotoDialogUi.button(button);
        button.setText(label);
        button.setTextSize(TypedValue.COMPLEX_UNIT_PX, unit * 15);
        button.setSingleLine(true);
        button.setPadding(px(16), 0, px(16), 0);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setOnClickListener(v -> {
            dialog.dismiss();
            if (!owner.isDestroyed() && !owner.isFinishing()) command.run();
        });
        button.setOnKeyListener((v, key, event) -> {
            if (key != KEYCODE_DPAD_UP || grid.getCount() == 0) return false;
            if (event.getAction() == ACTION_DOWN) {
                int index = current;
                grid.requestFocus();
                grid.setSelection(index);
            }
            return true;
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, px(44));
        if (actions.getChildCount() > 0) lp.leftMargin = px(10);
        actions.addView(button, lp);
        return button;
    }

    private void show(boolean library, boolean full) {
        FrameLayout backdrop = new FrameLayout(owner);
        backdrop.setBackgroundColor(BASE);
        backdrop.addView(page, new FrameLayout.LayoutParams(px(960), px(540), Gravity.CENTER));
        dialog.setOnDismissListener(d -> clear());
        dialog.show();
        dialog.setContentView(backdrop);
        dialog.getWindow().setLayout(-1, -1);
        load(library, full);
        // Returning from system settings can change full/partial access. Never keep
        // previews or queued thumbnails from a previous permission grant on screen.
        page.getViewTreeObserver().addOnWindowFocusChangeListener(focused -> {
            if (!dialog.isShowing()) return;
            if (!focused) {
                paused = true;
                clear();
            } else if (paused) {
                paused = false;
                boolean all = allowed(Build.VERSION.SDK_INT >= 33
                        ? Manifest.permission.READ_MEDIA_IMAGES : Manifest.permission.READ_EXTERNAL_STORAGE);
                boolean partial = Build.VERSION.SDK_INT >= 34
                        && allowed(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED);
                load(all || partial, all);
            }
        });
    }

    private boolean allowed(String name) {
        return owner.checkSelfPermission(name) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean valid(int request) {
        return request == session && dialog.isShowing() && !owner.isDestroyed() && !owner.isFinishing();
    }

    private void clear() {
        session++;
        previewId++;
        if (pendingPreview != null) pendingPreview.cancel(false);
        selection = null;
        grid.setAdapter(null);
        preview.showPhoto(null, style);
        title.setText("");
        dimensions.setText("");
        count.setText("");
        content.setVisibility(GONE);
        actions.setVisibility(GONE);
    }

    private void load(boolean read, boolean full) {
        int request = ++session;
        actions.setVisibility(GONE);
        footerLine.setVisibility(GONE);
        message.setVisibility(VISIBLE);
        message.setText("Đang tìm ảnh trên TV…");
        explanation.setVisibility(GONE);
        emptyArt.setVisibility(GONE);
        TILES.execute(() -> {
            List<TvGallery.Entry> images = TvGallery.loadAll(app, read, full);
            owner.runOnUiThread(() -> {
                if (!valid(request)) return;
                boolean empty = images.isEmpty();
                footerLine.setVisibility(empty ? GONE : VISIBLE);
                FrameLayout.LayoutParams bar = (FrameLayout.LayoutParams)actions.getLayoutParams();
                bar.width = px(empty ? 888 : 554);
                bar.leftMargin = px(empty ? 36 : 370);
                bar.topMargin = px(empty ? 342 : 455);
                actions.setLayoutParams(bar);
                actions.setGravity(empty ? Gravity.CENTER : Gravity.END | Gravity.CENTER_VERTICAL);
                actions.setVisibility(VISIBLE);
                permission.setVisibility(full ? GONE : VISIBLE);
                permission.setText(read ? "Đổi ảnh được phép" : "Cho phép xem ảnh");
                close.setVisibility(empty ? VISIBLE : GONE);
                if (empty) {
                    emptyArt.setVisibility(VISIBLE);
                    message.setText("Chưa có ảnh nào");
                    explanation.setVisibility(VISIBLE);
                    explanation.setText(full ? "Gửi ảnh từ điện thoại bằng mã QR để chọn làm hình nền."
                            : "Nhận ảnh bằng mã QR hoặc cho phép TV Style xem ảnh trên TV.");
                    receive.requestFocus();
                    return;
                }
                message.setVisibility(GONE);
                content.setVisibility(VISIBLE);
                columns = images.size() <= 4 ? 2 : 3;
                grid.setNumColumns(columns);
                int rows = columns;
                int gap = grid.getVerticalSpacing();
                int tileH = (px(271) - (rows - 1) * gap) / rows;
                int used = Math.min(rows, (images.size() + columns - 1) / columns);
                FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams)grid.getLayoutParams();
                // A single picture stays centered in the library pane.
                if (images.size() == 1) {
                    grid.setNumColumns(1);
                    columns = 1;
                    lp.width = px(206);
                    lp.leftMargin = px(623);
                } else {
                    lp.width = px(406);
                    lp.leftMargin = px(523);
                }
                lp.height = tileH * used + (used - 1) * gap;
                lp.topMargin = px(108) + (px(271) - lp.height) / 2;
                grid.setLayoutParams(lp);
                grid.setAdapter(new GalleryAdapter(images, tileH, request));
                current = Math.min(current, images.size()-1);
                grid.requestFocus();
                grid.setSelection(current);
                select(current);
            });
        });
    }

    private boolean move(View view, int key, KeyEvent event) {
        if (event.getAction() != ACTION_DOWN || grid.getCount() == 0) return false;
        int i = grid.getSelectedItemPosition();
        if (i < 0) return false;
        int last = grid.getCount() - 1;
        if (key == KEYCODE_DPAD_DOWN) {
            if (i / columns == last / columns) {
                applyWhenReady = false;
                receive.requestFocus();
                return true;
            }
            if (i + columns > last) {
                grid.setSelection(last);
                return true;
            }
        }
        if (key == KEYCODE_DPAD_UP && i < columns) return true;
        if (key == KEYCODE_DPAD_LEFT && i % columns == 0) return true;
        // A short path to receive/permission, even in a very long library.
        if (key == KEYCODE_DPAD_RIGHT && (i % columns == columns - 1 || i == last)) {
            applyWhenReady = false;
            receive.requestFocus();
            return true;
        }
        return false;
    }

    private void updateHint() {
        boolean active = grid.hasFocus() && !failed;
        applyHint.setAlpha(active ? 1f : .32f);
        applyHint.setImportantForAccessibility(active ? View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
                : View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
    }

    private void apply() {
        Uri chosen = selection;
        dialog.dismiss();
        choice.pick(chosen);
    }

    private void select(int index) {
        TvGallery.Entry entry = (TvGallery.Entry)grid.getItemAtPosition(index);
        if (entry == null || entry.uri.equals(selection)) return;
        current = index;
        selection = entry.uri;
        int ticket = ++previewId;
        failed = applyWhenReady = false;
        updateHint();
        loading = true;
        count.setText(String.format(Locale.ROOT, "%d / %d ảnh", index + 1, grid.getCount()));
        title.setText(entry.name);
        dimensions.setText("");
        // Use a cached tile immediately while the single preview worker decodes
        // the full crop. No flash of the previous photo during fast navigation.
        Bitmap draft = ((GalleryAdapter)grid.getAdapter()).cache.get(entry.uri);
        preview.showPhoto(draft, style);
        unavailable.setText(draft == null ? "Đang mở ảnh…" : "");
        preview.setContentDescription("Xem trước " + entry.name);
        int request = session;
        if (pendingPreview != null) pendingPreview.cancel(false);
        pendingPreview = PREVIEWS.submit(() -> {
            int[] size = new int[2];
            Bitmap photo = null;
            try {
                photo = PhotoImport.crop(app, entry.uri, size);
            } catch (IOException | RuntimeException | OutOfMemoryError unavailablePhoto) {
                photo = null;
            }
            Bitmap result = photo;
            owner.runOnUiThread(() -> {
                if (!valid(request) || ticket != previewId) {
                    if (result != null) result.recycle();
                    return;
                }
                loading = false;
                if (result == null) {
                    failed = true;
                    updateHint();
                    applyWhenReady = false;
                    preview.showPhoto(null, style);
                    unavailable.setText("Không đọc được ảnh này");
                    return;
                }
                preview.showPhoto(result, style);
                dimensions.setText(size[0] + " × " + size[1]);
                unavailable.setText("");
                if (applyWhenReady) apply();
            });
        });
    }

    private final class GalleryAdapter extends BaseAdapter {
        private final List<TvGallery.Entry> images;
        private final int height, request;
        private final LruCache<Uri, Bitmap> cache = new LruCache<Uri, Bitmap>(6 * 1024 * 1024) {
            @Override protected int sizeOf(Uri key, Bitmap bitmap) { return bitmap.getByteCount(); }
        };
        GalleryAdapter(List<TvGallery.Entry> items, int tileHeight, int generation) {
            images = items;
            height = tileHeight;
            request = generation;
        }

        public int getCount() { return images.size(); }
        public TvGallery.Entry getItem(int index) { return images.get(index); }
        public long getItemId(int index) { return index; }
        public View getView(int index, View old, ViewGroup parent) {
            Tile tile = old instanceof Tile ? (Tile)old : new Tile(height);
            TvGallery.Entry item = getItem(index);
            if (item.uri.equals(tile.getTag())) return tile;
            tile.setTag(item.uri);
            tile.setContentDescription(item.name);
            if (tile.load != null) tile.load.cancel(false);
            Bitmap cached = cache.get(item.uri);
            tile.image.setImageBitmap(cached);
            tile.error.setVisibility(GONE);
            if (cached == null) {
                tile.load = TILES.submit(() -> {
                    if (request != session) return;
                    Bitmap thumb;
                    try { thumb = TvGallery.thumbnail(app, item.uri); }
                    catch (OutOfMemoryError | RuntimeException error) { thumb = null; }
                    Bitmap result = thumb;
                    if (result != null) cache.put(item.uri, result);
                    owner.runOnUiThread(() -> {
                        if (!valid(request) || !item.uri.equals(tile.getTag())) return;
                        if (result != null) tile.image.setImageBitmap(result);
                        else tile.error.setVisibility(VISIBLE);
                    });
                });
            }
            return tile;
        }
    }

    private final class Tile extends FrameLayout {
        final ImageView image;
        final TextView error;
        Future<?> load;
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path mask = new Path();

        Tile(int height) {
            super(owner);
            setLayoutParams(new GridView.LayoutParams(-1, height));
            setFocusable(false);
            int inset = px(5);
            setPadding(inset, inset, inset, inset);
            image = new ImageView(owner);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setBackgroundColor(0xff292c32);
            addView(image, new FrameLayout.LayoutParams(-1, -1));
            error = text("Lỗi ảnh", 13, MUTED, false);
            error.setGravity(Gravity.CENTER);
            addView(error, new FrameLayout.LayoutParams(-1, -1));
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(3 * unit);
        }

        @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            float inset = px(5);
            mask.reset();
            mask.addRoundRect(inset, inset, w - inset, h - inset, 6*unit, 6*unit, Path.Direction.CW);
        }

        @Override protected void dispatchDraw(Canvas canvas) {
            canvas.save();
            canvas.clipPath(mask);
            super.dispatchDraw(canvas);
            canvas.restore();
            if (isPressed() || isSelected()) {
                ring.setColor(isPressed() ? Color.WHITE : GOLD);
                float pad = 1.6f * unit;
                canvas.drawRoundRect(pad, pad, getWidth()-pad, getHeight()-pad, 10*unit, 10*unit, ring);
            }
        }
        @Override protected void drawableStateChanged() {
            super.drawableStateChanged();
            invalidate();
        }
    }

    /** A phone beside a landscape display, only used for the empty library. */
    private static final class TransferMark extends View {
        private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path mountains = new Path();
        TransferMark(Context c) { super(c); }
        @Override protected void onDraw(Canvas c) {
            c.save();
            c.scale(getWidth()/116f, getHeight()/84f);
            pen.setStrokeWidth(3);
            pen.setStrokeCap(Paint.Cap.ROUND);
            pen.setStrokeJoin(Paint.Join.ROUND);
            pen.setColor(0xff686d76);
            pen.setStyle(Paint.Style.STROKE);
            c.drawRoundRect(4, 7, 100, 65, 6, 6, pen);
            c.drawLine(52, 66, 52, 76, pen);
            c.drawLine(32, 76, 71, 76, pen);
            pen.setColor(GOLD);
            mountains.reset();
            mountains.moveTo(15, 49); mountains.lineTo(34, 26); mountains.lineTo(54, 48);
            mountains.moveTo(46, 40); mountains.lineTo(55, 31); mountains.lineTo(70, 49);
            c.drawPath(mountains, pen);
            pen.setStyle(Paint.Style.FILL);
            pen.setColor(0xffffbb64);
            c.drawCircle(67, 22, 6, pen);
            pen.setColor(BASE);
            c.drawRoundRect(76, 27, 115, 84, 7, 7, pen);
            pen.setStyle(Paint.Style.STROKE);
            pen.setColor(GOLD);
            c.drawRoundRect(82, 32, 111, 80, 5, 5, pen);
            c.drawLine(93, 73, 100, 73, pen);
            c.restore();
        }
    }

    private static final class PhotoMark extends View {
        private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        PhotoMark(Context c) { super(c); }
        @Override protected void onDraw(Canvas canvas) {
            canvas.save();
            canvas.scale(getWidth()/32f, getHeight()/32f);
            pen.setColor(GOLD);
            pen.setStrokeWidth(2);
            pen.setStyle(Paint.Style.STROKE);
            pen.setStrokeCap(Paint.Cap.ROUND);
            pen.setStrokeJoin(Paint.Join.ROUND);
            canvas.drawRoundRect(2, 7, 30, 28, 4, 4, pen);
            canvas.drawLine(8, 3, 24, 3, pen);
            path.reset();
            path.moveTo(2.5f, 23); path.lineTo(10, 15); path.lineTo(18, 23);
            path.moveTo(15, 20); path.lineTo(19, 16); path.lineTo(29, 25);
            canvas.drawPath(path, pen);
            pen.setStyle(Paint.Style.FILL);
            pen.setColor(0xffffbb64);
            canvas.drawCircle(23, 13, 2.55f, pen);
            canvas.restore();
        }
    }
}
