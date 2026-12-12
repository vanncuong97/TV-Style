package vn.mivinhphuc.weather.studio;

import android.content.Context;
import android.graphics.*;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.Button;

/** A single remote target. Text stays accessible to Android even when drawn alongside artwork. */
final class MenuRow extends Button {
    static final int BASE = 0xff141518, PANEL = 0xff202226, TEXT = 0xfff5f5f6,
            MUTED = 0xffb8babf, GOLD = 0xffffe1ac, DARK = 0xff191a1d;
    static final int NONE=0, PHOTO=1, QR=2, INFO=3, PALETTE=4, POSITION=5,
            UPDATE=6, RESET=7, EXPAND=8, MOVE=9, SUN=10, DATE=11, RAIN=12, CHECK=13, CLARITY=14;
    private static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private final TextPaint ink = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path path = new Path();
    final String name;
    final int icon;
    private final float unit;
    private final boolean arrow;
    private String detail = "";
    private boolean stacked, checked;
    int spot = -1, iconSet = -1;
    int swatch;
    Bitmap thumbnail;

    MenuRow(Context c, float scale, int symbol, String label, boolean next) {
        super(c);
        unit = scale;
        icon = symbol;
        name = label;
        arrow = next;
        setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        setPadding(0,0,0,0);
        setBackground(null);
        setStateListAnimator(null);
        setAllCaps(false);
        setText(label);
        setFocusable(true);
        setMinHeight(0);
        setMinimumHeight(0);
        setMinWidth(0);
        setMinimumWidth(0);
        setIncludeFontPadding(false);
        setSingleLine(true);
        setEllipsize(TextUtils.TruncateAt.END);
        setHorizontallyScrolling(false);
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, 16 * scale);
    }
    boolean opensPage() { return arrow; }
    void detail(String value, boolean below) {
        if (detail.equals(value) && stacked == below) return;
        stacked = below;
        detail = value;
        setText(value.isEmpty() ? name : name + " · " + value);
        invalidate();
    }
    void checked(boolean value) {
        checked = value;
        setSelected(value);
        invalidate();
    }
    @Override protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate();
    }
    private void line(Canvas c, String s, float x, float y, float width, float size, int color, boolean strong, boolean end) {
        ink.setTypeface(strong ? MEDIUM : Typeface.DEFAULT);
        ink.setColor(color);
        ink.setTextSize(size);
        ink.setStyle(Paint.Style.FILL);
        ink.setTextAlign(end ? Paint.Align.RIGHT : Paint.Align.LEFT);
        if (width < 1) return;
        if (ink.measureText(s) > width) ink.setTextSize(Math.max(size*.86f, size * width / ink.measureText(s)));

        String fit = TextUtils.ellipsize(s, ink, width, TextUtils.TruncateAt.END).toString();
        c.drawText(fit,x,y - (ink.ascent()+ink.descent())*.5f,ink);
    }
    @Override protected void onDraw(Canvas c) {
        c.save();
        c.scale(unit, unit);
        float w = getWidth()/unit, h = getHeight()/unit, cy = h*.5f;
        boolean hot = isFocused() || isPressed();
        int fg = hot ? DARK : TEXT, dim = hot ? 0xff5c492c : MUTED;
        if (!isEnabled()) { fg = 0xff91949b; dim=0xff81848a; }
        ink.setStyle(Paint.Style.FILL);
        if (iconSet>=0 && !arrow) {
            // Keep icon colors on the same dark surface, including the focused cell.
            ink.setColor(hot?0xff493d2f:0xff2b2e33);
            c.drawRoundRect(1.5f,1.5f,w-1.5f,h-1.5f,9,9,ink);
            if(hot) {
                ink.setColor(GOLD);
                ink.setStyle(Paint.Style.STROKE);
                ink.setStrokeWidth(2.2f);
                c.drawRoundRect(1.5f,1.5f,w-1.5f,h-1.5f,9,9,ink);
            }
            WeatherIcons.draw(c,30,cy,42,2,true,iconSet,1.1f,115);
            line(c,name,56,cy,w-63,15,hot?GOLD:TEXT,hot,false);
            if (checked) drawSymbol(c,CHECK,w-13,13,GOLD,.72f);
            c.restore();
            return;
        }
        if (hot || spot>=0) {
            ink.setColor(isPressed()?0xffeec783:hot?GOLD:0xff313338);
            c.drawRoundRect(0, 1, w, h-1, 9, 9, ink);
        }
        if (spot >= 0) {
            float a = w/2 - 19, b = cy - 11;
            ink.setColor(hot ? 0xff70572e : 0xffa7abb1);
            ink.setStrokeWidth(1.4f);
            ink.setStyle(Paint.Style.STROKE);
            c.drawRoundRect(a,b,a+38,b+22,3,3,ink);
            ink.setStyle(Paint.Style.FILL);
            ink.setColor(hot ? DARK : checked ? GOLD : TEXT);
            a += 3 + (spot%3)*10; b += 3 + (spot/3)*5;
            c.drawRoundRect(a,b,a+12,b+6,1.5f,1.5f,ink);
            if (checked) drawSymbol(c,CHECK,w-15,cy,hot?DARK:GOLD,.74f);
            c.restore();
            return;
        }
        float left=15, right=w-15;
        if (iconSet>=0) {
            WeatherIcons.draw(c,left+13,cy,29,2,true,iconSet,hot?2.6f:1.1f,hot?205:115);
            left+=36;
        }
        if (icon != NONE) {
            drawSymbol(c,icon,left+10,cy,hot ? fg : 0xffdcdee2, icon==EXPAND?.88f:1f);
            left+=34;
        }
        if (thumbnail != null) {
            float tw = 66;
            RectF rect=new RectF(left,cy-18.56f,left+tw,cy+18.56f);
            c.save();
            path.reset();
            path.addRoundRect(rect,4,4,Path.Direction.CW);
            c.clipPath(path);
            ink.setColor(Color.WHITE);
            c.drawBitmap(thumbnail,null,rect,ink);
            c.restore();
            left+=tw+13;
        } else if (swatch != 0) {
            ink.setColor(swatch);
            c.drawCircle(left+10,cy,8,ink);
            ink.setColor(hot?0x99000000:0x99ffffff);
            ink.setStyle(Paint.Style.STROKE);
            ink.setStrokeWidth(1);
            c.drawCircle(left+10,cy,8,ink);
            left+=32;
        }
        if (checked) {
            drawSymbol(c,CHECK,right-8,cy,hot?DARK:GOLD,.92f);
            right-=27;
        } else if (arrow) {
            ink.setStyle(Paint.Style.STROKE);
            ink.setColor(dim);
            ink.setStrokeWidth(1.65f);
            ink.setStrokeCap(Paint.Cap.ROUND);
            ink.setStrokeJoin(Paint.Join.ROUND);
            path.reset(); path.moveTo(right-8,cy-4); path.lineTo(right-4,cy); path.lineTo(right-8,cy+4);
            c.drawPath(path,ink);
            right-=22;
        }
        boolean has = !detail.isEmpty();
        if (has && !stacked) {
            ink.setTextSize(15);
            ink.setTypeface(Typeface.DEFAULT);
            float used = Math.min(ink.measureText(detail)+2, (right-left)*.48f);
            line(c, detail,right,cy,used,15,dim,false,true);
            right-=used+12;
        }
        line(c,name,left,cy-(has&&stacked?9:0),right-left,icon==EXPAND?15:17,fg,true,false);
        if (has && stacked) line(c,detail,left,cy+11,right-left,14,dim,false,false);
        c.restore();
    }

    // Icons use a 24-unit grid with a common stroke, independent of any installed icon font.
    private void drawSymbol(Canvas c,int id,float x,float y,int color,float scale) {
        c.save();
        c.translate(x,y); c.scale(scale,scale); c.translate(-12,-12);
        ink.setStyle(Paint.Style.STROKE); ink.setStrokeCap(Paint.Cap.ROUND);
        ink.setStrokeJoin(Paint.Join.ROUND); ink.setStrokeWidth(1.7f); ink.setColor(color);
        path.reset();
        switch(id) {
            case PHOTO:
                c.drawRoundRect(2.5f,3.5f,21.5f,20.5f,3,3,ink); c.drawCircle(8,9,1.7f,ink);
                path.moveTo(3,18); path.lineTo(8,13); path.lineTo(11,16); path.lineTo(16,10); path.lineTo(21,15); break;
            case QR:
                c.drawRoundRect(3,3,9,9,1,1,ink); c.drawRoundRect(15,3,21,9,1,1,ink);
                c.drawRoundRect(3,15,9,21,1,1,ink);
                path.moveTo(14,14); path.lineTo(17,14); path.lineTo(17,17); path.lineTo(21,17);
                path.moveTo(14,18); path.lineTo(14,21); path.lineTo(17,21);
                c.drawPoint(21,21,ink); c.drawPoint(21,13,ink); break;
            case INFO:
                c.drawRoundRect(2,4,22,20,2.5f,2.5f,ink);
                c.drawLine(11,4,11,20,ink); c.drawLine(14.5f,10,18.5f,10,ink); c.drawLine(14.5f,14,17,14,ink);
                c.drawCircle(6.5f,12,1.7f,ink); break;
            case PALETTE:
                for(int i=0;i<3;i++) {
                    int yy=5+7*i, xx=i==1?15:8;
                    c.drawLine(3,yy,xx-2.4f,yy,ink); c.drawLine(xx+2.4f,yy,21,yy,ink); c.drawCircle(xx,yy,2.4f,ink);
                } break;
            case POSITION: case EXPAND:
                for(int i=0;i<4;i++) {
                    path.moveTo(3,9); path.lineTo(3,3); path.lineTo(9,3); c.drawPath(path,ink);
                    path.reset(); c.rotate(90,12,12);
                }
                if(id==POSITION)c.drawRoundRect(8,9,16,15,1,1,ink); break;
            case RESET:
                c.drawArc(4,4,20,20,209,306,false,ink);
                path.moveTo(4,3); path.lineTo(4,9); path.lineTo(10,9);
                c.drawLine(12,8,12,12,ink); c.drawLine(12,12,15,14,ink);
                break;
            case UPDATE:
                for(int i=0;i<2;i++) {
                    c.drawArc(3.5f,3.5f,20.5f,20.5f,195,140,false,ink);
                    path.moveTo(20,3); path.lineTo(20,9); path.lineTo(14,9);
                    c.drawPath(path,ink); path.reset(); c.rotate(180,12,12);
                }
                break;
            case MOVE:
                for(int i=0;i<4;i++){
                    c.drawLine(12,12,12,2,ink); c.drawLine(12,2,9,5,ink); c.drawLine(12,2,15,5,ink); c.rotate(90,12,12);
                } break;
            case SUN:
                c.drawCircle(12,12,4.5f,ink);
                for(int i=0;i<8;i++){ c.drawLine(12,2,12,4,ink); c.rotate(45,12,12); } break;
            case DATE:
                c.drawRoundRect(3,5,21,21,2,2,ink); c.drawLine(3,10,21,10,ink);
                c.drawLine(7,3,7,7,ink); c.drawLine(17,3,17,7,ink); break;
            case RAIN:
                for(int i=0;i<3;i++){ c.drawLine(5+7*i,19,5+7*i,i==1?4:10-i*2,ink); } break;
            case CLARITY:
                path.moveTo(2,12);
                path.cubicTo(6,3,18,3,22,12);
                path.cubicTo(18,21,6,21,2,12);
                path.close();
                c.drawCircle(12,12,3.4f,ink);
                break;
            case CHECK: path.moveTo(4,12); path.lineTo(9,17); path.lineTo(20,6); break;
        }
        c.drawPath(path,ink);
        ink.setStyle(Paint.Style.FILL);
        c.restore();
    }
}

