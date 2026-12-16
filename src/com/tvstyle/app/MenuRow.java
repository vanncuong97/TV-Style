package com.tvstyle.app;

import android.content.Context;
import android.graphics.*;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.Button;

/** A single remote target. Text stays accessible to Android even when drawn alongside artwork. */
final class MenuRow extends Button {
    static final int BASE = 0xff101316, PANEL = 0xff191d21, TEXT = 0xfff5f5f6,
            MUTED = 0xffb8babf, GOLD = 0xffffe1ac, DARK = 0xff191a1d;
    static final int NONE=0, PHOTO=1, QR=2, INFO=3, PALETTE=4, POSITION=5,
            UPDATE=6, RESET=7, EXPAND=8, MOVE=9, SUN=10, DATE=11, RAIN=12, CHECK=13, CLARITY=14, PIN=15, PHONE_SEND=16, ALBUM=17, RESIZE=18, SEARCH=19;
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
    // All settings on the home screen share a fixed baseline and a single focus outline.
    int homeTile=-1;
    boolean shelfChoice;
    private Shader veil;
    private final RectF tileBounds=new RectF();
    private void drawTile(Canvas c,float w,float h,boolean hot) {
        final float r=11;
        tileBounds.set(0,0,w,h);
        path.rewind();
        path.addRoundRect(tileBounds,r,r,Path.Direction.CW);
        c.save(); c.clipPath(path);
        ink.setStyle(Paint.Style.FILL);
        ink.setColor(hot?0xff34383c:0xff23282e);
        c.drawRect(tileBounds,ink);
        if(thumbnail!=null) {
            float half=w*thumbnail.getHeight()/(2f*thumbnail.getWidth());
            tileBounds.set(0,h/2-half,w,h/2+half);
            ink.setColor(Color.WHITE);
            c.drawBitmap(thumbnail,null,tileBounds,ink);
            if(veil==null) veil=new LinearGradient(0,0,0,h,new int[]{0x6b02070c,0x85040b10,0xe7080e15},
                    new float[]{0,.36f,1},Shader.TileMode.CLAMP);
            ink.setShader(veil);
            c.drawRect(0,0,w,h,ink);
            ink.setShader(null);
        }
        if(isPressed()) c.drawColor(0x28ffdb99);
        c.restore();
        ink.setStyle(Paint.Style.STROKE);
        ink.setColor(hot?GOLD:0x20ffffff);
        float edge=hot?2.3f:.8f;
        ink.setStrokeWidth(edge);
        c.drawRoundRect(edge/2,edge/2,w-edge/2,h-edge/2,r,r,ink);
        int tone=hot ? GOLD : 0xffe3e8ec;
        int glyph=homeTile==1?PHONE_SEND:homeTile==2?ALBUM:icon;
        drawSymbol(c,glyph,30,25,tone,1.18f);
        if(hot) {
            ink.setStyle(Paint.Style.STROKE);
            ink.setColor(GOLD); ink.setStrokeWidth(1.9f);
            path.rewind(); path.moveTo(w-28,20); path.lineTo(w-23,25); path.lineTo(w-28,30);
            c.drawPath(path,ink);
        }
        line(c,name,17,56,w-34,18,Color.WHITE,true,false);
        line(c,detail,17,80,w-34,14,thumbnail!=null?0xffe9edf1:hot?0xffffe7bc:0xffbfc7cf,false,false);
    }

    @Override protected void onDraw(Canvas c) {
        if(shelfChoice) return;
        c.save();
        c.scale(unit, unit);
        float w = getWidth()/unit, h = getHeight()/unit, cy = h*.5f;
        boolean hot = isFocused() || isPressed();
        if(homeTile>=0) { drawTile(c,w,h,hot); c.restore(); return; }
        int fg = hot ? GOLD : TEXT, dim = hot ? 0xfff2dec2 : MUTED;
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
        if(!hot && spot<0 && icon!=EXPAND && icon!=RESET) {
            ink.setColor(0xff2b3036);
            c.drawRoundRect(0,2,w,h-2,9,9,ink);
        }
        if (hot || spot>=0) {
            ink.setColor(isPressed()?0xff534330:hot?0xff393631:0xff313338);
            c.drawRoundRect(1,2,w-1,h-2,9,9,ink);
            if(hot) {
                ink.setColor(GOLD);
                ink.setStrokeWidth(2);
                ink.setStyle(Paint.Style.STROKE);
                c.drawRoundRect(1,2,w-1,h-2,9,9,ink);
                ink.setStyle(Paint.Style.FILL);
            }
        }
        if (spot >= 0) {
            float a = w/2 - 19, b = cy - 11;
            ink.setColor(hot ? GOLD : 0xffa7abb1);
            ink.setStrokeWidth(1.4f);
            ink.setStyle(Paint.Style.STROKE);
            c.drawRoundRect(a,b,a+38,b+22,3,3,ink);
            ink.setStyle(Paint.Style.FILL);
            ink.setColor(hot || checked ? GOLD : TEXT);
            a += 3 + (spot%3)*10; b += 3 + (spot/3)*5;
            c.drawRoundRect(a,b,a+12,b+6,1.5f,1.5f,ink);
            if (checked) drawSymbol(c,CHECK,w-15,cy,GOLD,.74f);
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
            ink.setColor(0x99ffffff);
            ink.setStyle(Paint.Style.STROKE);
            ink.setStrokeWidth(1);
            c.drawCircle(left+10,cy,8,ink);
            left+=32;
        }
        if (checked) {
            drawSymbol(c,CHECK,right-8,cy,GOLD,.92f);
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
        line(c,name,left,cy-(has&&stacked?9:0),right-left,(icon==EXPAND || icon==RESET)?15:17,fg,true,false);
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
            case PHONE_SEND:
                c.drawRoundRect(3.5f,1.5f,16.5f,22.5f,2.5f,2.5f,ink);
                c.drawLine(8.5f,19,11.5f,19,ink);
                c.drawLine(8,10.5f,22,10.5f,ink);
                path.moveTo(18.5f,7); path.lineTo(22,10.5f); path.lineTo(18.5f,14);
                break;
            case SEARCH:
                c.drawCircle(10,10,6.9f,ink);
                c.drawLine(15.2f,15.2f,21,21,ink);break;
            case RESIZE:
                c.drawRoundRect(3,3,21,21,3,3,ink);
                c.drawLine(8,16,16,8,ink);
                path.moveTo(8,12); path.lineTo(8,16); path.lineTo(12,16);
                path.moveTo(12,8); path.lineTo(16,8); path.lineTo(16,12); break;
            case ALBUM:
                c.drawRoundRect(1.5f,4,22.5f,19,2.4f,2.4f,ink);
                c.drawLine(8,22,16,22,ink);
                c.drawCircle(8,9.5f,1.5f,ink);
                path.moveTo(5,16); path.lineTo(9,13); path.lineTo(11,15);
                path.lineTo(16,10); path.lineTo(22,15.5f); break;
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
            case PIN:
                path.moveTo(12,22);
                path.cubicTo(10,19,4,13,4,10);
                path.cubicTo(4,0,20,0,20,10);
                path.cubicTo(20,13,14,19,12,22);
                c.drawCircle(12,10,2.6f,ink);
                break;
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

