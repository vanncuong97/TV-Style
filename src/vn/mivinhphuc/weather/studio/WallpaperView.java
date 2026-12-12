package vn.mivinhphuc.weather.studio;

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
    private Appearance style;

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
        data = style.weather() ? Weather.cached(getContext()) : null;
        invalidate();
    }

    private boolean framed;
    private final android.graphics.RectF frame = new android.graphics.RectF();
    private final android.graphics.Path edge = new android.graphics.Path();
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);

    void setFramed(boolean value) {
        framed=value;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        if (background == null) return;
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
        canvas.drawBitmap(background,0,0,filter);
        new Card(canvas,style,data).overlay(frosted);
        if(framed) {
            rim.setStyle(Paint.Style.STROKE);
            rim.setColor(0x2cffffff);
            rim.setStrokeWidth(3);
            canvas.drawPath(edge,rim);
        }
        canvas.restore();
    }
}

