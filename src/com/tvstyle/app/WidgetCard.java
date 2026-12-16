package com.tvstyle.app;

import android.graphics.*;
import java.util.Locale;
import static com.tvstyle.app.Appearance.Item.*;

/**
 * Original TV-sized layouts. All drawing coordinates are in the same 1280×720
 * logical space as Card. Nothing except the background is rasterised early.
 * Numbering matches the chooser. No data or bitmaps from the reference gallery.
 */
final class WidgetCard {
    final Canvas c;
    final Appearance s;
    final Weather.Data d;
    final int ink, muted, accent;
    private final Card text;
    private final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final WeatherPlace place;
    private final int n;
    private final boolean light, forecast, clock, date;
    private final String solar, lunar, weekday, time;
    private final float alpha;
    private float w, h, body;
    private static final int GOLD=0xffffcd73, BLUE=0xffa7ddff;
    private static final float PAD=22;

    WidgetCard(Card text, Canvas c, Appearance s, WeatherPlace place, Weather.Data d) {
        this.text=text; this.c=c; this.s=s; this.place=place;
        this.d=s.weather() ? d : null;
        n=s.widget();
        alpha=s.get(s.opacity())/100f;
        light=(n==9 || n==17) && alpha>=.4f;
        boolean custom=s.get(COLOR)!=COLOR.initial;
        int rgb=0xff000000 | s.get(COLOR);
        // Retain the chosen hue on bright themes while keeping enough contrast for TV viewing.
        int luma=(299*Color.red(rgb)+587*Color.green(rgb)+114*Color.blue(rgb))/1000;
        if (light && luma>116) {
            rgb=Color.rgb(Color.red(rgb)*94/luma,Color.green(rgb)*94/luma,Color.blue(rgb)*94/luma);
        }
        ink=custom ? rgb : light ? 0xff172b46 : 0xfffafbff;
        muted=custom ? ink : light ? 0xff345272 : 0xffd5e3f2;
        accent=custom ? ink : light ? 0xff085d92 : n==12 || n==1 || n==13 ? GOLD : BLUE;
        clock=s.hasClock(); forecast=s.on(FORECAST);
        long now=System.currentTimeMillis();
        long mins=(now/60000L+420L)%1440;
        time=String.format(Locale.US,"%02d:%02d",mins/60,mins%60);
        date=s.calendar() && s.calendarVisible();
        VietnameseDates.Civil today=VietnameseDates.local(now);
        weekday=date && s.on(WEEKDAY) ? today.weekdayLabel() : "";
        solar=date && s.on(SOLAR) ? today.dateLabel() : "";
        VietnameseDates.Lunar l=date && s.on(LUNAR) ? VietnameseDates.lunar(today) : null;
        lunar=!date || !s.on(LUNAR) ? "" : l==null ? "Ngoài phạm vi lịch âm" : l.label();
    }

    // Width and height are the usable area before the common date and credit.
    private void size(float width,float height) { w=width+PAD*2; body=height; }
    private void measure() {
        if (d==null) { size(clock?416:340, (clock?85:0)+(s.weather()?72:0)+(date?72:0)); }
        else switch(n) {
            case 1: size(488,119); break;
            case 2: size(384,166); break;
            case 3: size(468,104+(forecast?94:0)); break;
            case 4: size(date?482:258,146); break;
            case 5: size(forecast?396:332,179); break;
            case 6: size(390,208); break;
            case 7: size(416,106+(forecast?196:0)); break;
            case 8: size(335,141+(forecast?200:0)); break;
            case 9: size(464,109+(forecast?87:0)); break;
            case 10: size(504,63+(forecast?95:0)); break;
            case 11: size(560,94+(forecast?110:0)); break;
            case 12: size(371,122+(forecast?97:0)); break;
            case 13: size(468,158); break;
            case 14: size(440,163); break;
            case 15: size(468,135); break;
            case 16: size(470,120+(forecast?104:0)); break;
            case 17: size(470,99+(forecast?119:0)); break;
            case 18: size(448,67+(forecast?115:0)); break;
            case 19: size(534,63+(forecast?167:0)); break;
            default: size(540,63+(forecast?157:0)); break;
        }
        h=2*PAD+body+(date && d!=null && n!=4?37:0)+(d!=null?Card.CREDIT_HEIGHT:0);
    }

    void draw(Bitmap glass) {
        measure();
        float scale=Math.min(s.get(SCALE)/100f,Math.min((Card.WIDTH-72)/w,(Card.HEIGHT-48)/h));
        float x=36+(Card.WIDTH-72-w*scale)*s.get(X)/1000f;
        float y=24+(Card.HEIGHT-48-h*scale)*s.get(Y)/1000f;
        int saved=c.save();
        c.translate(x,y); c.scale(scale,scale);
        background(glass,x,y,scale);
        c.translate(PAD,PAD);
        w-=PAD*2;
        if (d==null) offline();
        else {
            switch(n) {
                case 1: twinClock(); break;
                case 2: largeReading(); break;
                case 3: glassPanel(); break;
                case 4: columns(); break;
                case 5: tiles(); break;
                case 6: flip(); break;
                case 7: dailyClock(); break;
                case 8: tower(); break;
                case 9: centeredHours(); break;
                case 10: horizon(); break;
                case 11: eightHours(); break;
                case 12: amber(); break;
                case 13: landscape(); break;
                case 14: rainPanel(); break;
                case 15: compass(); break;
                case 16: atmosphere(); break;
                default: extended();
            }
            if (date && n!=4) calendarBar();
            if (n!=4) text.drawCredit(w,h-2*PAD,w,muted,light ? 0xff804300 : GOLD);
        }
        c.restoreToCount(saved);
    }
    private int opacity(int color) {
        return Color.argb(Math.round(Color.alpha(color)*alpha),Color.red(color),Color.green(color),Color.blue(color));
    }
    private void fill(int color) {
        brush.setShader(null); brush.setColor(color); brush.setStyle(Paint.Style.FILL);
    }
    private void box(float l,float t,float r,float b,float round,int color) {
        fill(opacity(color));
        c.drawRoundRect(l,t,r,b,round,round,brush);
    }
    void rule(float x,float y,float x2,float y2,int color,float thickness) {
        fill(color); brush.setStrokeWidth(thickness);
        c.drawLine(x,y,x2,y2,brush);
    }
    private void background(Bitmap glass,float x,float y,float scale) {
        if (alpha==0) return;
        float radius=s.get(RADIUS);
        Path mask=new Path();
        mask.addRoundRect(new RectF(0,0,w,h),radius,radius,Path.Direction.CW);
        int saved=c.save();
        c.clipPath(mask);
        if (glass!=null && alpha<1f) {
            fill(0xffffffff);
            brush.setAlpha(Math.min(255,Math.round(alpha*480)));
            c.drawBitmap(glass,null,new RectF(-x/scale,-y/scale,(Card.WIDTH-x)/scale,(Card.HEIGHT-y)/scale),brush);
        }
        int from=0xff162b40,to=0xff09121f;
        boolean day=d==null || d.isDay;
        boolean wet=d!=null && d.code>=45;
        if (light) { from=0xffffffff; to=0xfff3f8ff; }
        else switch(n) {
            case 3: from=0xc7466582; to=0xaf0f1e32; break;
            case 5: case 12: from=0xff090b11; to=0xff000207; break;
            case 6: from=0xff26659d; to=0xff132b48; break;
            case 8: case 16:
                from=!day ? 0xff11194b : wet ? 0xff46576e : 0xff173c87;
                to=!day ? 0xff50305d : wet ? 0xff223549 : 0xff075783; break;
            case 10: from=0xff223f68; to=0xff702f51; break;
            case 11: from=0xff21366f; to=0xff244c83; break;
            case 13: from=day?0xff1c719e:0xff122553; to=day?0xff6ab5bc:0xff4565a1; break;
            case 14: from=0xff294b5c; to=0xff0d1829; break;
            case 15: from=0xff002f3b; to=0xff06516b; break;
            case 18: case 20: from=0xff211f29; to=0xff111117; break;
        }
        fill(0xffffffff);
        brush.setShader(new LinearGradient(0,0,n==13?0:w,h,opacity(from),opacity(to),Shader.TileMode.CLAMP));
        c.drawRect(0,0,w,h,brush);
        if (d!=null && (n==13 || n==14 || n==16 || n==8)) sky(day,wet);
        fill(opacity(n==12?GOLD:n==3?0xafffffff:0x50ffffff));
        brush.setStyle(Paint.Style.STROKE);
        brush.setStrokeWidth(n==12?3:1.3f);
        c.drawRoundRect(1,1,w-1,h-1,radius,radius,brush);
        c.restoreToCount(saved);
    }
    private void sky(boolean day,boolean wet) {
        float sx=w*.77f,sy=h*.21f;
        boolean glow=n==8 || n==16;
        if (glow) { sx=w*.59f; sy=h*.06f; }
        fill(0xffffffff);
        brush.setShader(new RadialGradient(sx,sy,w*.47f,opacity(glow ? (wet?0x356fa9c6:day?0x5fffc065:0x748696fd) : (wet?0x669ec9d7:day?0xbfffd999:0x9b8696fd)),
                0x00cde4ff,Shader.TileMode.CLAMP));
        c.drawRect(0,0,w,h,brush);
        if (n==13) {
            if (!wet) {
                fill(opacity(day?0xffffe2a9:0xfff3f4ff));
                c.drawCircle(sx,sy,day?29:18,brush);
            }
            for (int i=0;i<3;i++) {
                float base=h*(.44f+i*.125f);
                Path ridge=new Path();
                ridge.moveTo(0,base);
                ridge.cubicTo(w*.26f,base-62+i*34,w*.32f,base+96-i*24,w*.59f,base+6);
                ridge.cubicTo(w*.83f,base-83+i*25,w*.91f,base+20,w,base-25);
                ridge.lineTo(w,h);ridge.lineTo(0,h);ridge.close();
                fill(opacity(i==0?0xad557f96:i==1?0xd12a556d:0xff102d44));
                c.drawPath(ridge,brush);
            }
        }
        if (wet || n==14) {
            for (int i=1;i<=52;i++) {
                float x=(i*137)%w, y=(i*53)%h;
                if (n==14) {
                    fill(opacity(0x53cae7ef)); c.drawCircle(x,y,i%3+1.7f,brush);
                    fill(opacity(0xa0ffffff)); c.drawCircle(x-1,y-1,1,brush);
                } else rule(x,y,x-4,y+10,opacity(0x45d4eeff),1.3f);
            }
        }
    }

    // Common typography keeps the user's sharpness, icon family and colours.
    private float fs(Appearance.Item item,float base) { return base*s.get(item)/100f; }
    private void left(String str,float x,float y,float max,float size,int color,boolean bold) {
        if (str!=null) text.label(str,x,y,max,size,color,bold);
    }
    void center(String str,float x,float y,float max,float size,int color,boolean bold) {
        text.align(Paint.Align.CENTER);
        left(str,x,y,max,size,color,bold);
        text.align(Paint.Align.LEFT);
    }
    private void right(String str,float x,float y,float max,float size,int color,boolean bold) {
        text.align(Paint.Align.RIGHT);
        left(str,x,y,max,size,color,bold);
        text.align(Paint.Align.LEFT);
    }
    void icon(float x,float y,float size,int code,boolean day) {
        if (s.on(SYMBOL) && size>0) text.symbol(x,y,size,code,day);
    }
    private void name(float x,float y,float max) {
        if (place!=null) left(place.fullName(),x,y,max,fs(LOCATION,19),accent,true);
    }
    private void desc(float x,float y,float max) {
        left(d.description,x,y,max,fs(DESCRIPTION,19),ink,false);
    }
    // Keep the weather sign next to the measured number, even at subzero temperatures.
    private void reading(float x,float y,float span,float font,float diameter,boolean centered) {
        float size=fs(TEMPERATURE,font), ico=fs(SYMBOL,diameter);
        float gap=size>0 && ico>0 ? diameter*.25f : 0;
        brush.setTextSize(size); brush.setTypeface(Typeface.DEFAULT_BOLD);
        float tw=size>0 ? brush.measureText(d.temperature) : 0;
        float k=Math.min(1,span/Math.max(1,tw+gap+ico));
        if (centered) x+=(span-(tw+gap+ico)*k)/2;
        left(d.temperature,x,y,tw*k,size*k,ink,true);
        icon(x+(tw+gap+ico/2)*k,y,ico*k,d.code,d.isDay);
    }
    private void stats(float x,float y,float span,int color) {
        String[] values={d.range,d.humidity==null?null:"Ẩm "+d.humidity,d.rain==null?null:"Mưa "+d.rain};
        Appearance.Item[] control={RANGE,HUMIDITY,RAIN};
        int visible=0;
        for(int i=0;i<3;i++) if(values[i]!=null && s.on(control[i])) visible++;
        if (visible==0) return;
        float step=span/visible;
        for(int i=0;i<3;i++) if(values[i]!=null && s.on(control[i])) {
            left(values[i],x,y,step-7,fs(control[i],17),color,false);
            x+=step;
        }
    }
    private void calendarBar() {
        float y=body+23;
        rule(0,body+3,w,body+3,light?0x401d415e:0x44d7e9ff,1);
        float a=weekday.isEmpty()?0:1, b=solar.isEmpty()?0:1.17f, z=lunar.isEmpty()?0:1.52f;
        float u=w/(a+b+z);
        left(weekday,0,y,u*a-6,fs(WEEKDAY,17),ink,true);
        if (a==0) left(solar,0,y,u*b-6,fs(SOLAR,18),ink,true);
        else center(solar,u*(a+b/2),y,u*b-6,fs(SOLAR,18),ink,true);
        right(lunar,w,y,u*z-6,fs(LUNAR,17),accent,false);
    }
    private void dates(float x,float y,float span) {
        left(weekday,x,y,span,fs(WEEKDAY,18),accent,true);
        left(solar,x,y+37,span,fs(SOLAR,31),ink,true);
        left(lunar,x,y+74,span,fs(LUNAR,19),muted,false);
    }
    private void offline() {
        float y=0;
        if(clock) { center(time,w/2,34,w,67,ink,false); y=85; }
        if(s.weather()) {
            center(place==null?"Chọn địa điểm":"Chưa có dữ liệu",w/2,y+15,w,24,ink,true);
            if (place==null || s.on(LOCATION))
                center(place==null?"Mở TV Style":place.fullName(),w/2,y+46,w,
                        place==null ? 19 : fs(LOCATION,19),accent,false);
            y+=72;
        }
        if (date) {
            center(weekday+(weekday.isEmpty() || solar.isEmpty()?"":"  ·  ")+solar,w/2,y+14,w,
                    Math.max(fs(WEEKDAY,22),fs(SOLAR,24)),ink,true);
            center(lunar,w/2,y+54,w,fs(LUNAR,21),accent,false);
        }
    }
    private void hours(float y,int count,boolean rain) {
        int how=Math.min(count,d.hours.length);
        if(how==0) { center("Chưa có dự báo giờ",w/2,y+37,w,17,muted,false);return; }
        float stride=w/how;
        for (int i=0;i<how;i++) {
            Weather.Hour hr=d.hours[i];
            float x=stride*(i+.5f);
            center(hr.hour+"h",x,y+11,stride-4,fs(FORECAST,16),muted,false);
            icon(x,y+42,Math.min(36,fs(FORECAST,30)),hr.code,hr.isDay);
            center(hr.temp+"°",x,y+72,stride-3,fs(FORECAST,18),ink,true);
            if(rain && s.on(RAIN) && hr.rain>=0)
                center(hr.rain+"%",x,y+96,stride-3,fs(RAIN,14),accent,false);
        }
    }
    private void compact(float y) {
        reading(0,y,202,36,40,false);
        if (place!=null) right(place.fullName(),w,y-13,w-213,fs(LOCATION,17),accent,true);
        right(d.description,w,y+13,w-213,fs(DESCRIPTION,17),ink,false);
    }
    private void twinClock() {
        left(time,0,48,237,83,ink,false);
        reading(259,46,w-259,37,43,false);
        name(0,98,240); desc(259,98,w-259);
    }
    private void largeReading() {
        name(0,12,202);
        right(d.description,w,12,w-210,fs(DESCRIPTION,19),muted,false);
        reading(0,79,w,78,71,false);
        stats(0,149,w,ink);
    }
    private void glassPanel() {
        name(0,11,222);
        right(d.description,w,11,235,fs(DESCRIPTION,18),ink,false);
        reading(0,59,203,44,46,false);
        stats(215,60,w-215,muted);
        if(forecast) {
            rule(0,99,w,99,0x56ffffff,1);
            hours(106,6,false);
        }
    }
    private void columns() {
        float x=date?250:0;
        if(date) {
            dates(0,31,210);
            rule(227,14,227,132,0x66ffffff,1);
        }
        name(x,18,w-x); reading(x,73,w-x,49,57,false); desc(x,125,w-x);
        text.drawCredit(x,h-2*PAD,w-x,muted,GOLD,Paint.Align.LEFT);
    }
    private void tiles() {
        if (!forecast) {
            box(0,0,w,71,17,0xff343439);
            center(time,w/2,34,w-14,45,ink,true);
            box(0,79,w,body,17,0xff323238);
            reading(11,128,w*.49f,34,38,true);
            name(w*.56f,111,w*.41f);
            desc(w*.56f,144,w*.41f);
            return;
        }
        float left=199;
        box(0,0,left,71,17,0xff343439);
        center(time,left/2,34,left-14,45,ink,true);
        box(0,79,left,body,17,0xff323238);
        reading(12,118,left-24,37,38,true);
        center(d.description,left/2,155,left-10,fs(DESCRIPTION,15),muted,false);
        float start=left+10;
        if(place!=null) center(place.fullName(),(w+start)/2,35,w-start-4,fs(LOCATION,17),0xfff0c3f5,true);
        int len=Math.min(2,d.hours.length);
        if(len==0) {center("Chưa có dự báo", (w+start)/2,121,w-start,16,muted,false);return;}
        float stride=(w-start+8)/len;
        for(int i=0;i<len;i++) {
            Weather.Hour hr=d.hours[i];
            float x=start+i*stride;
            box(x,79,x+stride-8,body,16,0xff36343b);
            float mid=x+(stride-8)/2;
            center(hr.hour+"h",mid,98,stride-15,fs(FORECAST,15),muted,false);
            icon(mid,129,Math.min(35,fs(FORECAST,29)),hr.code,hr.isDay);
            center(hr.temp+"°",mid,159,stride-15,fs(FORECAST,17),ink,true);
        }
    }
    private void flip() {
        for(int i=0;i<2;i++) {
            float x=i*(w/2+5),r=x+w/2-5;
            box(x,0,r,135,14,0xfffbfcff);
            box(x,68,r,135,14,0x28566c8f);
            center(time.substring(i*3,i*3+2),(x+r)/2,65,r-x-8,99,alpha>.38f?0xff172635:ink,false);
            rule(x,67,r,67,opacity(0x64556374),1.5f);
        }
        box(0,142,w,body,11,0xff0a1625);
        name(13,160,143); desc(13,188,143);
        icon(w/2,145,fs(SYMBOL,67),d.code,d.isDay);
        right(d.temperature,w-12,175,130,fs(TEMPERATURE,36),ink,true);
    }

    private void dailyClock() {
        icon(52,44,fs(SYMBOL,66),d.code,d.isDay);
        center(d.temperature,52,89,108,fs(TEMPERATURE,21),ink,true);
        right(time,w,43,164,56,ink,false);
        name(117,25,126); desc(117,54,126);
        if (!forecast) return;
        hours(103,6,false);
        rule(0,191,w,191,0x50ffffff,1);
        int days=Math.min(3,d.days.length);
        if (days==0) { center("Chưa có dự báo ngày",w/2,242,w,17,muted,false); return; }
        int lo=100, hi=-100;
        for(int i=0;i<days;i++) {
            lo=Math.min(lo,d.days[i].low); hi=Math.max(hi,d.days[i].high);
        }
        float k=(w-179)/Math.max(1,hi-lo);
        for(int i=0;i<days;i++) {
            Weather.Day day=d.days[i];
            float y=211+i*34;
            left(day.label,0,y,38,fs(FORECAST,16),muted,true);
            icon(55,y,Math.min(29,fs(FORECAST,25)),day.code,true);
            right(day.low+"°",119,y,47,fs(FORECAST,17),ink,false);
            fill(0x806b7b91);
            c.drawRoundRect(130,y-5,w-49,y+5,5,5,brush);
            fill(i==0?GOLD:0xff8ae5bf);
            c.drawRoundRect(130+(day.low-lo)*k-2,y-5,130+(day.high-lo)*k+2,y+5,5,5,brush);
            right(day.high+"°",w,y,43,fs(FORECAST,17),ink,true);
        }
    }
    private void tower() {
        name(0,11,185);
        right(time,w,17,136,36,ink,true);
        reading(0,68,194,44,46,false);
        right(d.description,w,72,130,fs(DESCRIPTION,17),ink,false);
        stats(0,119,w,muted);
        if(!forecast) return;
        rule(0,143,w,143,0x55ffffff,1);
        hours(152,5,false);
        rule(0,246,w,246,0x55ffffff,1);
        int days=Math.min(4,d.days.length);
        if(days==0) { center("Chưa có dự báo ngày",w/2,292,w,16,muted,false);return; }
        float stride=w/days;
        for(int i=0;i<days;i++) {
            Weather.Day day=d.days[i]; float x=stride*(i+.5f);
            center(day.label,x,266,stride-5,fs(FORECAST,16),muted,true);
            icon(x,295,Math.min(33,fs(FORECAST,28)),day.code,true);
            center(day.range,x,324,stride-6,fs(FORECAST,16),ink,true);
        }
    }
    private void centeredHours() {
        if(place!=null) center(place.fullName(),w/2,10,w,fs(LOCATION,18),muted,false);
        reading(0,54,w,42,43,true);
        center(d.description,w/2,95,w,fs(DESCRIPTION,15),muted,false);
        if(forecast) hours(109,7,false);
    }
    private void horizon() {
        compact(31);
        if(!forecast) return;
        int len=Math.min(6,(d.hours.length+1)/2);
        if(len==0) {center("Chưa có dự báo giờ",w/2,110,w,17,muted,false);return;}
        float stride=w/len;
        for(int i=0;i<len;i++) {
            Weather.Hour hr=d.hours[2*i];
            float x=stride*(i+.5f);
            int shade=hr.isDay ? hr.code>=45?0xff617fa1:0xff448bc2 : 0xff0c1433;
            fill(shade);
            c.drawRoundRect(x-stride/2+1,64,x+stride/2-1,103,9,9,brush);
            icon(x,83,Math.min(34,fs(FORECAST,28)),hr.code,hr.isDay);
            center(hr.hour+"h",x,119,stride-4,fs(FORECAST,16),muted,false);
            center(hr.temp+"°",x,143,stride-4,fs(FORECAST,17),ink,true);
        }
    }
    private void eightHours() {
        name(0,12,172);
        desc(0,52,167);
        reading(353,35,w-353,44,50,true);
        stats(0,78,333,muted);
        if(forecast) {
            rule(0,94,w,94,0x40ffffff,1);
            hours(97,8,true);
        }
    }
    private void amber() {
        name(0,10,w-122);
        right(d.description,w,10,122,fs(DESCRIPTION,16),ink,false);
        reading(0,59,w,49,54,true);
        stats(0,105,w,muted);
        if(forecast) hours(128,5,false);
    }
    private void landscape() {
        name(0,11,235);
        reading(0,73,266,58,56,false);
        desc(0,136,246);
    }
    private void rainPanel() {
        name(0,19,215);
        desc(0,59,215);
        reading(230,41,w-230,43,43,true);
        boolean band=alpha>.45f && s.get(COLOR)==COLOR.initial;
        if(band) box(-7,92,w+7,body-2,14,0xfffffdff);
        int label=band?0xff112f44:ink;
        stats(8,113,w-8,label);
        String speed=d.wind==null ? "Chưa có số liệu gió" : "Gió  "+d.wind;
        left(speed,8,143,w-16,17,label,true);
    }
    private void compass() {
        name(0,13,210);
        reading(0,66,275,53,56,false);
        right(d.description,w-92,18,144,fs(DESCRIPTION,17),ink,false);
        stats(0,119,332,muted);
        float x=w-40,y=61;
        fill(0x97a8d6df);brush.setStyle(Paint.Style.STROKE);brush.setStrokeWidth(1.6f);
        c.drawCircle(x,y,37,brush);
        for (int i=0;i<16;i++) {
            double angle=i*Math.PI/8;
            float dx=(float)Math.sin(angle),dy=(float)Math.cos(angle);
            rule(x+dx*32,y+dy*32,x+dx*36,y+dy*36,0x99ffffff,i%4==0?2.5f:1);
        }
        if (d.direction>=0) {
            int checkpoint=c.save();c.translate(x,y); c.rotate(d.direction);
            Path needle=new Path();
            needle.moveTo(0,-25);needle.lineTo(9,7);needle.lineTo(0,2);needle.lineTo(-9,7);needle.close();
            fill(GOLD);c.drawPath(needle,brush);c.restoreToCount(checkpoint);
            String[] dirs={"B","ĐB","Đ","ĐN","N","TN","T","TB"};
            center(dirs[Math.round(d.direction/45f)%8],x,9,62,15,accent,true);
        } else center("–",x,y,45,18,muted,false);
        center(d.wind==null?"Chưa rõ":d.wind,x,118,88,16,ink,true);
    }
    private void atmosphere() {
        name(0,12,w-212);
        reading(0,59,227,49,51,false);
        right(d.description,w,51,206,fs(DESCRIPTION,20),ink,false);
        stats(0,106,w,muted);
        if(forecast) {
            box(-7,130,w+7,body-1,16,0x55052450);
            hours(135,5,false);
        }
    }
    private void extended() {
        float top=67;
        if(n==17) {
            name(0,11,w-127);
            left(d.temperature,0,58,w*.39f,fs(TEMPERATURE,43),ink,true);
            left(d.description,w*.41f,58,w*.33f,fs(DESCRIPTION,19),muted,false);
            icon(w-51,44,fs(SYMBOL,66),d.code,d.isDay);
            top=99;
        } else compact(31);
        if(!forecast) return;
        rule(0,top,w,top,light?0x50203b51:0x44ffffff,1);
        int checkpoint=c.save();
        c.translate(0,top+11);
        ForecastArt.draw(this,n,w,body-top-11);
        c.restoreToCount(checkpoint);
    }
}

