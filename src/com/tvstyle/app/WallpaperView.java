package com.tvstyle.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Draw at the same aspect ratio and with the same renderer as the Projectivy service. */
final class WallpaperView extends View {
    private final Paint filter = new Paint(Paint.FILTER_BITMAP_FLAG);
    private Bitmap background, frosted;
    private String albumKey = "";
    private int theme = -1;
    private Weather.Data data;
    private WeatherPlace place;
    private Appearance style;
    private final Runnable tick = this::refreshTime;

    private void refreshTime() {
        if (style == null || !isShown() || getWindowVisibility() != VISIBLE) return;
        // Re-select the next local hours from the saved response. Never fetch from a timer.
        if (style.hasHourly() && style.weather()) data = Weather.cached(getContext(), place);
        invalidate();
    }

    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        removeCallbacks(tick);
        if (visibility == VISIBLE) refreshTime();
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(tick);
        super.onDetachedFromWindow();
    }

    WallpaperView(Context context) {
        super(context);
        setContentDescription("Xem trước hình nền Projectivy");
    }

    void update(Appearance appearance, boolean reloadPhoto) {
        style = appearance;
        int selected = style.get(Appearance.Item.THEME);
        String selectedKey = selected == Appearance.PHONE ? PhoneAlbum.key(getContext()) : "";
        if (theme != selected || reloadPhoto || !albumKey.equals(selectedKey)) {
            albumKey = selectedKey;
            theme = selected;
            background = Card.background(getContext(), theme);
            frosted = Card.frost(background);
        }
        place = style.weather() ? WeatherPlace.read(getContext()) : null;
        data = Weather.cached(getContext(), place);
        invalidate();
    }

    // This view is a separate instance, never the editor's saved wallpaper.
    void showPhoto(Bitmap photo, Appearance current) {
        background = photo;
        frosted = photo == null ? null : Card.frost(photo);
        style = current;
        place = style.weather() ? WeatherPlace.read(getContext()) : null;
        data = Weather.cached(getContext(), place);
        invalidate();
    }

    // Borrowed by the settings page, never recycled or modified by a shelf.
    Bitmap backdrop() { return background; }
    Weather.Data readings() { return data; }
    WeatherPlace forecastPlace() { return place; }

    private boolean framed;
    private final android.graphics.RectF crop = new android.graphics.RectF();
    private final android.graphics.RectF frame = new android.graphics.RectF();
    private final android.graphics.Path edge = new android.graphics.Path();
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);

    void setFramed(boolean value) {
        framed=value;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        removeCallbacks(tick);
        if (background == null) return;
        if (isShown() && getWindowVisibility() == VISIBLE && (style.hasClock() || style.hasHourly())) {
            long interval = style.hasClock() ? WallpaperExport.MINUTE : WallpaperExport.HOUR;
            postDelayed(tick, WallpaperExport.nextTick(interval));
        }
        float scale = Math.min((float)getWidth()/Card.WIDTH, (float)getHeight()/Card.HEIGHT);
        canvas.save();
        canvas.translate((getWidth()-Card.WIDTH*scale)/2,(getHeight()-Card.HEIGHT*scale)/2);
        canvas.scale(scale,scale);
        if(framed) {
            frame.set(0,0,Card.WIDTH,Card.HEIGHT);
            edge.reset();
            edge.addRoundRect(frame,22,22,android.graphics.Path.Direction.CW);
            canvas.clipPath(edge);
        }
        if (theme < 0) {
            // Temporary gallery thumbnails may be portrait. Center-crop like the final image.
            float factor = Math.max(Card.WIDTH/(float)background.getWidth(), Card.HEIGHT/(float)background.getHeight());
            float dx = (Card.WIDTH - factor*background.getWidth())/2;
            float dy = (Card.HEIGHT - factor*background.getHeight())/2;
            crop.set(dx, dy, Card.WIDTH-dx, Card.HEIGHT-dy);
            canvas.drawBitmap(background, null, crop, filter);
            canvas.drawColor(0x22000000);
        } else canvas.drawBitmap(background,0,0,filter);
        new Card(canvas, style, place, data).overlay(frosted);
        if(framed) {
            rim.setStyle(Paint.Style.STROKE);
            rim.setColor(0x2cffffff);
            rim.setStrokeWidth(3);
            canvas.drawPath(edge,rim);
        }
        canvas.restore();
    }
}

