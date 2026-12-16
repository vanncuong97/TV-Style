package com.tvstyle.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import java.util.List;

import static com.tvstyle.app.Appearance.Item.LAYOUT;
import static com.tvstyle.app.Appearance.Item.SCALE;

/** The buttons are the real focus and accessibility targets. Their parent tiles
 * paint the pictures and labels without changing navigation or committing trials. */
final class ChoiceShelf extends LinearLayout {
    private static final int GOLD = 0xffffe1ac, BASE = 0xff101316;
    private static final int PER_GROUP = 4;
    private static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);

    private final float unit;
    private final boolean templates;
    private final Appearance saved;
    private final String[] groups;
    private final Header header;
    private final Tile[] tiles;
    private int group = -1;

    // Four small reusable surfaces, regardless of the total number of templates.
    private final Bitmap[] samples = new Bitmap[PER_GROUP];
    private final int[] rendered = {-1, -1, -1, -1};
    private final Bitmap backdrop, glass;
    private WeatherPlace place;
    private Weather.Data weather;

    ChoiceShelf(Context c, float unit, boolean templates, Appearance saved,
                List<MenuRow> entries, String[] groups, Bitmap backdrop) {
        super(c);
        this.unit = unit;
        this.templates = templates;
        this.saved = saved;
        this.groups = groups;
        this.backdrop = backdrop;
        if (templates && backdrop != null) glass = Card.frost(backdrop);
        else if (templates) {
            glass = Bitmap.createBitmap(48, 27, Bitmap.Config.ARGB_8888);
            glass.eraseColor(0xff22394a);
        } else glass = null;

        setOrientation(VERTICAL);
        setBackgroundColor(BASE);
        setLayoutDirection(LAYOUT_DIRECTION_LTR);
        setPadding(dp(31), 0, dp(31), dp(16));
        header = new Header(c);
        addView(header, new LinearLayout.LayoutParams(-1, dp(templates ? 38 : 43)));
        LinearLayout strip = new LinearLayout(c);
        strip.setOrientation(HORIZONTAL);
        addView(strip, new LinearLayout.LayoutParams(-1, 0, 1));
        tiles = new Tile[entries.size()];
        for (int i = 0; i < tiles.length; i++) {
            Tile tile = new Tile(c, entries.get(i), i);
            tiles[i] = tile;
            LinearLayout.LayoutParams bounds = new LinearLayout.LayoutParams(0, -1, 1);
            bounds.leftMargin = bounds.rightMargin = dp(5);
            strip.addView(tile, bounds);
        }
        reveal(templates ? saved.get(LAYOUT) : 0);
        refresh();
    }

    private int dp(float n) { return Math.round(unit * n); }

    /** Called before requesting focus so a newly exposed choice can receive it. */
    void reveal(int index) {
        if (index < 0 || index >= tiles.length) return;
        int next = templates ? index / PER_GROUP : 0;
        if (group == next) return;
        group = next;
        int first = templates ? next * PER_GROUP : 0;
        int end = templates ? Math.min(first + PER_GROUP, tiles.length) : tiles.length;
        for (int i = first; i < end; i++) {
            tiles[i].setVisibility(VISIBLE);
            tiles[i].invalidate();
        }
        for (int i = 0; i < tiles.length; i++)
            if (i < first || i >= end) tiles[i].setVisibility(GONE);
        header.update();
    }

    void refresh() {
        if (templates) {
            place = saved.weather() ? WeatherPlace.read(getContext()) : null;
            weather = place == null ? null : Weather.cached(getContext(), place);
            java.util.Arrays.fill(rendered, -1);
        }
        for (Tile tile : tiles) if (tile.getVisibility() == VISIBLE) tile.invalidate();
    }

    private Bitmap sample(int index) {
        int slot = index % PER_GROUP;
        if (rendered[slot] == index) return samples[slot];
        if (samples[slot] == null) {
            samples[slot] = Bitmap.createBitmap(384, 192, Bitmap.Config.ARGB_8888);
            samples[slot].setDensity(Bitmap.DENSITY_NONE);
        }
        Bitmap image = samples[slot];
        Canvas c = new Canvas(image);
        c.drawColor(0xff22394a);
        Appearance style = saved.copy();
        style.set(LAYOUT, index);
        style.anchor(4);
        style.set(SCALE, 150);
        // Tall layouts already fill the height. Wider ones can be brought closer.
        int n = style.widget();
        float zoom = n == 7 || n == 8 ? .95f : n > 0 ? 1.18f
                : index == Appearance.STRIP || index == Appearance.HORIZONTAL
                || index == Appearance.MINIMAL || index == Appearance.BIG_DATE ? 1.32f : 1f;
        float scale = image.getHeight() * zoom / Card.HEIGHT;
        c.translate(image.getWidth() * .5f, image.getHeight() * .5f);
        c.scale(scale, scale);
        c.translate(-Card.WIDTH * .5f, -Card.HEIGHT * .5f);
        if (backdrop != null && !backdrop.isRecycled()) {
            float width = Math.max(Card.WIDTH, image.getWidth() / scale);
            float height = width * backdrop.getHeight() / backdrop.getWidth();
            float l = (Card.WIDTH - width) * .5f, t = (Card.HEIGHT - height) * .5f;
            c.drawBitmap(backdrop, null, new RectF(l,t,l+width,t+height), new Paint(Paint.FILTER_BITMAP_FLAG));
        }
        new Card(c, style, place, weather).overlay(glass);
        rendered[slot] = index;
        return image;
    }

    private static float baseline(Paint p, float center) {
        return center - (p.ascent() + p.descent()) * .5f;
    }

    private final class Header extends View {
        private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path caret = new Path();
        private String title, count;
        Header(Context context) {
            super(context);
            ink.setTypeface(MEDIUM);
        }
        void update() {
            title = templates ? groups[group] : "Chọn hình nền có sẵn";
            count = templates ? "Nhóm " + (group + 1) + " / " + groups.length : "4K";
            setContentDescription(title + ", " + count);
            invalidate();
        }
        @Override protected void onDraw(Canvas c) {
            float right = getWidth() / unit - 5, cy = getHeight() / unit * .5f;
            c.save();
            c.scale(unit, unit);
            ink.setStyle(Paint.Style.FILL);
            ink.setColor(0xfff6f6f7);
            ink.setTextSize(17);
            c.drawText(title, 5, baseline(ink, cy), ink);
            ink.setColor(GOLD);
            ink.setTextSize(14);
            float x = right - ink.measureText(count) - (templates ? 26 : 0);
            c.drawText(count, x, baseline(ink, cy), ink);
            if (templates) {
                ink.setStyle(Paint.Style.STROKE);
                ink.setStrokeWidth(1.7f);
                ink.setStrokeCap(Paint.Cap.ROUND);
                ink.setStrokeJoin(Paint.Join.ROUND);
                caret.rewind();
                caret.moveTo(x-23, cy+2); caret.lineTo(x-18, cy-3); caret.lineTo(x-13, cy+2);
                caret.moveTo(right-13, cy-2); caret.lineTo(right-8, cy+3); caret.lineTo(right-3, cy-2);
                c.drawPath(caret, ink);
            }
            c.restore();
        }
    }

    private final class Tile extends FrameLayout {
        private final MenuRow button;
        private final int index;
        private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final RectF frame = new RectF(), crop = new RectF();
        private final Path edge = new Path();

        Tile(Context c, MenuRow row, int index) {
            super(c);
            this.index = index;
            button = row;
            setAddStatesFromChildren(true);
            addView(row, new FrameLayout.LayoutParams(-1, -1));
        }
        @Override protected void drawableStateChanged() {
            super.drawableStateChanged();
            invalidate();
        }
        @Override protected void dispatchDraw(Canvas c) {
            super.dispatchDraw(c);
            float w = getWidth() / unit, h = getHeight() / unit;
            if (w < 10 || h < 40) return;
            boolean focused = button.isFocused() || button.isPressed();
            Bitmap picture = templates ? sample(index) : button.thumbnail;
            c.save();
            c.scale(unit, unit);
            float top = templates ? 1.5f : 5;
            frame.set(1.5f, top, w-1.5f, h-(templates ? 28 : 32));
            edge.rewind();
            edge.addRoundRect(frame, 8, 8, Path.Direction.CW);
            c.save();
            c.clipPath(edge);
            ink.setStyle(Paint.Style.FILL);
            ink.setColor(0xffffffff);
            if (picture != null && !picture.isRecycled()) {
                float fit = Math.max(frame.width()/picture.getWidth(), frame.height()/picture.getHeight());
                float halfW = fit * picture.getWidth() / 2, halfH = fit * picture.getHeight() / 2;
                crop.set(frame.centerX()-halfW,frame.centerY()-halfH,
                         frame.centerX()+halfW,frame.centerY()+halfH);
                c.drawBitmap(picture, null, crop, ink);
            } else c.drawColor(0xff29353f);
            if (!focused) c.drawColor(0x30060a0d);
            c.restore();
            ink.setStyle(Paint.Style.STROKE);
            ink.setStrokeWidth(focused ? 2 : 1);
            ink.setColor(focused ? GOLD : 0x24ffffff);
            c.drawPath(edge, ink);
            ink.setStyle(Paint.Style.FILL);
            if (button.isSelected()) {
                float cx = frame.right-14, cy = frame.top+14;
                ink.setColor(0x55000000);
                c.drawCircle(cx, cy, 9.5f, ink);
                ink.setColor(GOLD);
                c.drawCircle(cx, cy, 8.5f, ink);
                ink.setStrokeWidth(1.8f);
                ink.setStrokeCap(Paint.Cap.ROUND);
                ink.setColor(BASE);
                c.drawLine(cx-3.7f,cy,cx-1,cy+2.7f,ink);
                c.drawLine(cx-1,cy+2.7f,cx+4,cy-2.8f,ink);
            }
            ink.setTextAlign(Paint.Align.CENTER);
            ink.setColor(focused ? GOLD : 0xffd5d8dc);
            ink.setTypeface(MEDIUM);
            ink.setTextSize(templates ? 14.5f : 13.5f);
            float needed = ink.measureText(button.name);
            if (needed > w-3) ink.setTextSize(ink.getTextSize() * (w-3) / needed);
            c.drawText(button.name, w/2, baseline(ink, frame.bottom+14), ink);
            c.restore();
        }
    }
}
