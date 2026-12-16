package com.tvstyle.app;

import android.content.Context;
import android.graphics.*;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.util.List;
import static com.tvstyle.app.MenuRow.*;

/** The current wallpaper extends behind both open rows. No second photo decode. */
final class OpenShelf extends FrameLayout {
    private final float unit;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF bounds=new RectF(0,0,960,540);
    private final Shader fade=new LinearGradient(0,0,0,320,
            new int[]{0xbb090e14,0x41090e14,0x710d1116,0xd7111418,0xff101316},
            new float[]{0,.25f,.44f,.74f,1}, Shader.TileMode.CLAMP);
    private final Shader side=new LinearGradient(0,0,490,0,0x59070a0e,0,Shader.TileMode.CLAMP);
    private final TextView city, degrees, notice;
    private final View sun;
    private Bitmap photo;
    private Weather.Data weather;
    private int symbol;
    private int d(float v) { return Math.round(v*unit); }

    private void put(View v,float x,float y,float w,float h) {
        LayoutParams p=new LayoutParams(d(x+w)-d(x),d(y+h)-d(y));
        p.leftMargin=d(x); p.topMargin=d(y);
        addView(v,p);
    }
    private <T extends TextView> T label(T text,String value,int size,int gravity) {
        text.setTextSize(TypedValue.COMPLEX_UNIT_PX,unit*size);
        text.setTypeface(Typeface.create("sans-serif-medium",0));
        text.setTextColor(TEXT);
        text.setGravity(gravity|Gravity.CENTER_VERTICAL);
        text.setIncludeFontPadding(false);
        text.setSingleLine(true);
        text.setEllipsize(android.text.TextUtils.TruncateAt.END);
        text.setText(value);
        text.setShadowLayer(d(3),0,d(1),0x7f000000);
        return text;
    }
    OpenShelf(Context c,float scale,View brand,List<MenuRow> tiles) {
        super(c);
        unit=scale;
        setWillNotDraw(false);
        setClipChildren(false);
        setClipToPadding(false);
        put(brand,40,19,210,49);
        city=label(new TextView(c),"",17,Gravity.END);
        degrees=label(new TextView(c),"",18,Gravity.END);
        sun=new View(c) {
            @Override protected void onDraw(Canvas canvas) {
                if(weather!=null) WeatherIcons.draw(canvas,getWidth()/2f,getHeight()/2f,d(27),
                        weather.code,weather.isDay,symbol,1.25f,135);
            }
        };
        put(city,465,21,263,45);
        put(sun,737,21,32,45);
        put(degrees,770,21,65,45);
        TextClock clock=label(new TextClock(c),"",21,Gravity.END);
        clock.setFormat12Hour("HH:mm");
        clock.setFormat24Hour("HH:mm");
        put(clock,844,21,76,45);
        put(label(new TextView(c),"Hình nền",22,Gravity.START),41,124,540,37);
        put(label(new TextView(c),"Widget thời tiết",22,Gravity.START),41,284,540,37);
        for(int i=0;i<6;i++) {
            MenuRow cell=tiles.get(i);
            cell.homeTile=i;
            put(cell,40+298*(i%3),168+160*(i/3),284,101);
        }
        View rule=new View(c);
        rule.setBackgroundColor(0x28ffffff);
        put(rule,40,458,880,1);
        put(tiles.get(6),32,471,204,44);
        put(tiles.get(7),240,471,191,44);
        notice=label(new TextView(c),"",15,Gravity.END);
        notice.setTextColor(GOLD);
        notice.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        put(notice,438,471,482,44);
    }

    void showMessage(CharSequence value) { notice.setText(value); }

    void update(Bitmap image, WeatherPlace place,Weather.Data data,int icon) {
        photo=image;
        weather=data; symbol=icon;
        city.setText(place==null ? "" : place.fullName());
        city.setTranslationX(data==null?d(107):0);
        degrees.setText(data==null ? "" : data.temperature);
        sun.invalidate();
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        c.drawColor(0xff101316);
        c.save();
        c.scale(unit,unit);
        c.clipRect(0,0,960,320);
        paint.setColor(Color.WHITE);
        if(photo!=null) c.drawBitmap(photo,null,bounds,paint);
        paint.setShader(side); c.drawRect(0,0,960,320,paint);
        paint.setShader(fade); c.drawRect(0,0,960,320,paint);
        paint.setShader(null);
        if(city.length()>0) {
            paint.setColor(0x79ffffff);
            c.drawRect(851,34,852,53,paint);
        }
        c.restore();
    }
}
