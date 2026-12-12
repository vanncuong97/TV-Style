package vn.mivinhphuc.weather.studio;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Region;
import android.graphics.Shader;

/** Original scalable 64-unit artwork, shared by the chooser, live preview and JPEG export. */
final class WeatherIcons {
    private static final int CLASSIC=0, LINE=1, DUO=2, GLASS=3, SUNSET=4, JADE=5,
            CANDY=6, PAPER=7, PIXEL=8, BADGE=9, COMIC=10;
    private static final int WHITE=0xfff7fbff, INK=0xff142139, GOLD=0xffffca4c, BLUE=0xff69ceff;
    private final Canvas canvas;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int set, edge;
    private final float edgeWidth;

    static void draw(Canvas c, float x, float y, float size, int code, boolean day, int set,
            float edgeWidth, int edgeAlpha) {
        if (size<=0) return;
        int checkpoint=c.save();
        try {
            c.translate(x,y);
            c.scale(size/64f,size/64f);
            WeatherIcons icon=new WeatherIcons(c,set,edgeWidth,edgeAlpha);
            if(set==CLASSIC) {
                if(edgeWidth>0) icon.symbolPass(code,day,true);
                icon.symbolPass(code,day,false);
            } else icon.drawCondition(code,day);
        } finally { c.restoreToCount(checkpoint); }
    }

    private WeatherIcons(Canvas c,int set,float width,int alpha) {
        canvas=c;
        this.set=set;
        edgeWidth=width;
        edge=(alpha<<24)|0x00040910;
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
    }

    private static Path circle(float x,float y,float r) {
        Path p=new Path();
        p.addCircle(x,y,r,Path.Direction.CW);
        return p;
    }
    private static Path polygon(float... points) {
        Path p=new Path();
        p.moveTo(points[0],points[1]);
        for(int i=2;i<points.length;i+=2) p.lineTo(points[i],points[i+1]);
        p.close();
        return p;
    }
    private void fill(Path path,int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        canvas.drawPath(path,paint);
    }
    private void shade(Path path,Shader shader) {
        paint.setShader(shader);
        fill(path,WHITE);
        paint.setShader(null);
    }
    private void line(Path path,int color,float width) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(color);
        paint.setStrokeWidth(width);
        canvas.drawPath(path,paint);
    }
    private void stroke(Path path,int color,float width) {
        if(edgeWidth>0) line(path,edge,width+edgeWidth*1.6f);
        line(path,color,width);
    }
    private void rim(Path path) {
        if(edgeWidth>0) line(path,edge,edgeWidth*1.6f+(set==COMIC?4:0));
    }
    private void solid(Path path,int color) {
        rim(path);
        // Outline first so the ink cannot swallow tiny rays, stars or raindrops.
        if(set==COMIC) line(path,INK,4.6f);
        fill(path,color);
    }
    private void drawCondition(int code,boolean day) {
        if(set==BADGE) {
            Path disc=circle(0,0,29);
            rim(disc);
            shade(disc,new LinearGradient(0,-26,0,27,day?0xff2657a0:0xff3e327d,0xff102442,Shader.TileMode.CLAMP));
            line(disc,0xffffd582,2.8f);
            canvas.scale(.73f,.73f);
        }
        boolean partial=code==1 || code==2;
        boolean mist=code==45 || code==48;
        boolean wet=code>=51;
        boolean snow=(code>=71&&code<=77)||code==85||code==86;
        if(code==0) {
            sky(day);
            return;
        }
        Path cloud=cloudShape();
        if(partial) {
            cloud.offset(0,10);
            canvas.save();
            // The sun or moon always sits behind the cloud, even for open line icons.
            canvas.clipPath(cloud,Region.Op.DIFFERENCE);
            canvas.translate(-9,-9);
            canvas.scale(.68f,.68f);
            sky(day);
            canvas.restore();
        } else if(wet||mist) cloud.offset(0,-8);
        if(set==LINE||set==DUO) {
            stroke(cloud,set==LINE?WHITE:0xff8be5ff,set==LINE?3.6f:5);
        } else {
            drawCloud(cloud,partial?10:wet||mist?-8:0);
        }
        if(mist||wet) precipitation(mist,snow,code);
    }

    private Path cloudShape() {
        if(set==PIXEL) return polygon(-27,8,-27,-5,-22,-5,-22,-10,-11,-10,-11,-15,-6,-15,
                -6,-20,10,-20,10,-15,15,-15,15,-10,20,-10,20,-5,25,-5,25,0,29,0,29,10,
                24,10,24,15,-22,15,-22,8);
        if(set==PAPER) return polygon(-28,5,-22,-8,-13,-9,-6,-18,8,-19,16,-9,24,-7,29,5,20,15,-18,15);
        Path cloud=new Path();
        if(set==CANDY||set==COMIC) {
            cloud.moveTo(-15,-8);
            cloud.cubicTo(-13,-23,10,-24,13,-10);
            cloud.cubicTo(30,-14,35,12,18,15);
            cloud.cubicTo(12,17,8,15,5,14);
            cloud.cubicTo(-1,19,-10,17,-13,14);
            cloud.cubicTo(-31,18,-34,-8,-15,-8);
        } else if(set==JADE) {
            cloud.moveTo(-16,14);
            cloud.cubicTo(-33,14,-32,-9,-16,-9);
            cloud.cubicTo(-10,-23,12,-25,15,-7);
            cloud.cubicTo(28,-7,30,6,25,11);
            cloud.quadTo(22,14,15,14);
        } else {
            cloud.moveTo(-15,14);
            cloud.cubicTo(-31,14,-32,-9,-16,-10);
            cloud.cubicTo(-9,-10,-9,-19,3,-19);
            cloud.cubicTo(13,-19,18,-12,19,-5);
            cloud.cubicTo(32,-4,32,14,18,14);
        }
        cloud.close();
        return cloud;
    }
    private void drawCloud(Path cloud,float y) {
        rim(cloud);
        switch(set) {
            case GLASS:
                shade(cloud,new LinearGradient(-8,y-16,12,y+14,0xffe8ffff,0xff749dff,Shader.TileMode.CLAMP));
                canvas.save();
                canvas.clipPath(cloud);
                fill(circle(-12,y-28,32),0x76ffffff);
                fill(circle(19,y+28,28),0x575f5fe9);
                canvas.restore();
                line(cloud,0xd2e4ffff,1.9f);
                break;
            case SUNSET:
                shade(cloud,new LinearGradient(0,y-14,0,y+14,0xffffefac,0xffff876f,Shader.TileMode.CLAMP));
                canvas.save();
                canvas.clipPath(cloud);
                fill(polygon(-32,y+4,32,y+4,32,y+7,-32,y+7),0xffd84f69);
                fill(polygon(-32,y+10,32,y+10,32,y+15,-32,y+15),0xffaf4679);
                canvas.restore();
                break;
            case JADE:
                fill(cloud,0xff8ffce3);
                canvas.save();
                canvas.clipPath(cloud);
                fill(circle(-23,y+31,33),0xff22d6b7);
                fill(circle(21,y+24,29),0xff06999b);
                Path wave=new Path();
                wave.moveTo(-26,y+12);
                wave.cubicTo(-6,y+12,5,y-2,28,y-2);
                line(wave,0xffd3ffdd,2.2f);
                canvas.restore();
                break;
            case CANDY:
                shade(cloud,new RadialGradient(-6,y-18,39,new int[]{WHITE,0xffeedbff,0xffac8be4,0xff7359ba},
                        new float[]{0,.53f,.85f,1},Shader.TileMode.CLAMP));
                Path glint=new Path();
                glint.moveTo(-9,y-9);
                glint.quadTo(-7,y-14,-2,y-14);
                line(glint,WHITE,3.8f);
                fill(circle(-19,y,2.2f),WHITE);
                break;
            case PAPER:
                fill(cloud,0xffcfeeff);
                canvas.save();
                canvas.clipPath(cloud);
                fill(polygon(-28,y+5,-12,y-10,-2,y+15,-19,y+16),0xff7499cb);
                fill(polygon(-2,y+15,9,y-20,17,y-8,21,y+15),0xff94b8ef);
                fill(polygon(-2,y+15,24,y-7,32,y+17),0xff5881c9);
                fill(polygon(-14,y-9,8,y-19,-2,y+14),WHITE);
                canvas.restore();
                break;
            case PIXEL:
                fill(cloud,0xffb5e6fe);
                canvas.save();
                canvas.clipPath(cloud);
                fill(polygon(-28,y-22,4,y-22,4,y-12,-8,y-12,-8,y-6,-18,y-6,-18,y+1,-28,y+1),WHITE);
                fill(polygon(-25,y+9,10,y+9,10,y+4,19,y+4,19,y-1,30,y-1,30,y+16,-25,y+16),0xff6d99dd);
                canvas.restore();
                break;
            case COMIC:
                fill(cloud,WHITE);
                canvas.save();
                canvas.clipPath(cloud);
                fill(polygon(-29,y+9,-14,y+11,5,y+7,26,y-1,31,y+20,-29,y+20),0xffa7dcff);
                canvas.restore();
                line(cloud,INK,3.8f);
                break;
            default: fill(cloud,WHITE);
        }
    }

    private void sky(boolean day) {
        if(!day) {
            moon();
            return;
        }
        if(set==PIXEL) {
            Path sun=polygon(-18,-9,-13,-9,-13,-14,-8,-14,-8,-19,8,-19,8,-14,13,-14,13,-9,18,-9,
                    18,9,13,9,13,14,8,14,8,19,-8,19,-8,14,-13,14,-13,9,-18,9);
            solid(sun,0xffffcd44);
            fill(polygon(-12,-8,-5,-8,-5,-13,5,-13,5,-8,-5,-8,-5,-3,-12,-3),0xfffffaab);
            fill(polygon(-8,14,8,14,8,9,13,9,13,-1,18,-1,18,9,13,9,13,14,8,14,8,19,-8,19),0xffff8a30);
            for(int i=0;i<4;i++) {
                solid(polygon(-3,-30,3,-30,3,-24,-3,-24),GOLD);
                solid(polygon(16,-22,22,-22,22,-16,16,-16),GOLD);
                canvas.rotate(90);
            }
            return;
        }
        if(set==SUNSET) {
            Path sun=circle(0,0,26);
            rim(sun);
            shade(sun,new LinearGradient(0,-25,0,24,0xffffe576,0xfffd604e,Shader.TileMode.CLAMP));
            canvas.save();
            canvas.clipPath(sun);
            for(int y=1;y<26;y+=7)
                fill(polygon(-26,y,26,y,26,y+3,-26,y+3),0xffa63e6e);
            canvas.restore();
            return;
        }
        int color=set==LINE?WHITE:set==JADE?0xffd9ff84:set==CANDY?0xffff9885:
                set==GLASS?0xffb6f5ff:set==COMIC?0xffffb520:GOLD;
        int rays=set==JADE||set==PAPER?12:8;
        canvas.save();
        for(int i=0;i<rays;i++) {
            if(set==PAPER||set==JADE) {
                solid(polygon(0,-30,4,-21,0,-18,-4,-21),i%2==0?color:set==JADE?0xff56ebc0:0xfff78541);
            } else if(set==COMIC) {
                solid(polygon(-3.6f,-21,0,-28.5f,3.6f,-21),color);
            } else {
                Path beam=new Path();
                beam.moveTo(0,-23); beam.lineTo(0,-28);
                stroke(beam,color,set==LINE?3.6f:set==CANDY?6:4.6f);
            }
            canvas.rotate(360f/rays);
        }
        canvas.restore();
        Path sun=circle(0,0,16);
        if(set==LINE||set==DUO) stroke(sun,color,set==LINE?3.6f:5);
        else if(set==GLASS||set==CANDY) {
            rim(sun);
            shade(sun,new RadialGradient(-6,-8,26,WHITE,set==GLASS?0xff489cff:0xffff6855,Shader.TileMode.CLAMP));
            line(sun,color,2);
            fill(circle(-6,-7,3.3f),WHITE);
        } else {
            solid(sun,color);
            if(set==PAPER) fill(polygon(-16,0,0,-16,16,0,0,16),0xffffe477);
        }
    }

    private void moon() {
        int color=set==LINE?WHITE:set==GLASS?0xffb3dcff:set==SUNSET?0xffffb087:
                set==JADE?0xff86ffce:set==CANDY?0xffe9c2ff:0xffffde82;
        Path moon;
        if(set==PIXEL) {
            moon=polygon(-26,-9,-21,-9,-21,-16,-15,-16,-15,-21,-5,-21,-5,-26,2,-26,
                    2,-18,-4,-18,-4,-5,2,-5,2,2,9,2,9,7,26,7,26,14,20,14,20,20,13,20,
                    13,25,-9,25,-9,20,-20,20,-20,14,-26,14);
        } else if(set==PAPER) {
            moon=polygon(-26,-5,-16,-20,0,-26,-7,-12,-3,4,12,11,26,8,13,23,-5,26,-21,15);
        } else {
            moon=circle(-1,0,25);
            moon.op(circle(12,-11,22),Path.Op.DIFFERENCE);
        }
        if(set==LINE||set==DUO) stroke(moon,color,set==LINE?3.6f:4.6f);
        else if(set==CANDY||set==GLASS||set==SUNSET||set==PAPER||set==JADE) {
            rim(moon);
            shade(moon,new LinearGradient(-18,-14,12,20,color,set==SUNSET?0xfffc6078:set==JADE?
                    0xff16b6ad:set==CANDY?0xffa176eb:set==PAPER?0xfffd994a:0xff7089f8,Shader.TileMode.CLAMP));
            if(set==GLASS) line(moon,WHITE,1.7f);
            if(set==PAPER) fill(polygon(-26,-5,-3,4,-5,26),0xffffbf4a);
            if(set==CANDY) fill(circle(-17,-8,3),WHITE);
        } else solid(moon,color);
        if(set==PIXEL)
            solid(polygon(12,-23,17,-23,17,-18,22,-18,22,-13,17,-13,17,-8,12,-8,12,-13,7,-13,7,-18,12,-18),WHITE);
        else {
            solid(polygon(13,-23,16,-16,23,-13,16,-10,13,-3,10,-10,3,-13,10,-16),set==DUO?BLUE:WHITE);
            if(set!=COMIC) solid(circle(24,-23,2.4f),color);
        }
    }

    private void precipitation(boolean mist,boolean snow,int code) {
        int color=set==LINE?WHITE:set==DUO?0xff639aff:set==GLASS?0xffbacdff:
                set==SUNSET?0xffffb995:set==JADE?0xff66ffe0:set==CANDY?0xffff91bd:
                set==PAPER?0xff87b3ff:set==BADGE?0xff7be4ee:BLUE;
        if(mist) {
            Path fog=new Path();
            fog.moveTo(-22,15); fog.lineTo(9,15);
            fog.moveTo(-9,24); fog.lineTo(22,24);
            stroke(fog,color,set==LINE?3.6f:5);
        } else if(code>=95) {
            Path bolt=set==PIXEL?polygon(-7,2,7,2,7,10,2,10,2,14,11,14,11,19,4,19,4,24,
                    -2,24,-2,29,-9,29,-9,23,-5,23,-5,19,-11,19,-11,13,-7,13):
                    polygon(-2,1,11,1,3,12,12,12,-7,30,-3,18,-12,18);
            solid(bolt,set==LINE?WHITE:set==SUNSET?0xfffff1b7:0xffffca38);
        } else {
            for(int i=-1;i<=1;i++) {
                canvas.save();
                canvas.translate(i*15,i==0?22:18);
                if(snow) {
                    if(set==PIXEL) solid(polygon(-3,-3,3,-3,3,3,-3,3),WHITE);
                    else {
                        Path flake=new Path();
                        flake.moveTo(-4.5f,0); flake.lineTo(4.5f,0);
                        flake.moveTo(0,-4.5f); flake.lineTo(0,4.5f);
                        stroke(flake,set==LINE?WHITE:0xffcdf4ff,3.1f);
                    }
                } else if(set==GLASS||set==CANDY||set==COMIC) {
                    Path drop=new Path();
                    drop.moveTo(1,-6);
                    drop.cubicTo(-14,10,10,10,1,-6);
                    solid(drop,color);
                } else if(set==PIXEL||set==PAPER) {
                    solid(set==PIXEL?polygon(-1,-6,5,-6,5,1,1,1,1,6,-5,6,-5,0,-1,0):
                            polygon(4,-7,3,3,-4,7,-3,-3),color);
                } else {
                    Path rain=new Path();
                    rain.moveTo(2,-5); rain.lineTo(-2,5);
                    stroke(rain,color,set==LINE?3.6f:5);
                }
                canvas.restore();
            }
        }
    }

    // The original v2.1 set remains unchanged for existing installations.
    private void symbolPass(int code, boolean day, boolean border) {
        canvas.save();
        float rim = border ? edgeWidth * 1.45f : 0;
        int outline = edge;
        paint.setStyle(border ? Paint.Style.FILL_AND_STROKE : Paint.Style.FILL);
        paint.setStrokeWidth(rim);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeCap(Paint.Cap.ROUND);
        if (code >= 0 && code <= 2) {
            float center = code == 0 ? 0 : -8;
            float radius = code == 0 ? 21 : 16;
            paint.setColor(border ? outline : day ? 0xffffce69 : 0xffffedb3);
            if (day) {
                canvas.drawCircle(center, center, radius, paint);
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setStrokeWidth(3 + rim);
                for (int i = 0; i < 8; i++) {
                    canvas.drawLine(center, center-radius-5, center, center-radius-9, paint);
                    canvas.rotate(45, center, center);
                }
            } else {
                Path moon = new Path(), cutout = new Path();
                moon.addCircle(center, center, radius, Path.Direction.CW);
                cutout.addCircle(center + 10, center - 8, radius, Path.Direction.CW);
                moon.op(cutout, Path.Op.DIFFERENCE);
                canvas.drawPath(moon, paint);
            }
        }
        if (code != 0) {
            boolean rain = code >= 51;
            if (rain) canvas.translate(0, -6);
            paint.setColor(border ? outline : 0xffe0efff);
            paint.setStrokeWidth(rim);
            canvas.drawCircle(-13, 5, 12, paint);
            canvas.drawCircle(4, 0, 17, paint);
            canvas.drawRoundRect(-27, 3, 29, 20, 9, 9, paint);
            if (rain || code == 45 || code == 48) {
                paint.setStrokeWidth(4 + rim);
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setColor(border ? outline : 0xff8ddaed);
                if (code == 45 || code == 48) canvas.drawLine(-17, 27, 17, 27, paint);
                else if (code >= 95) {
                    paint.setColor(border ? outline : 0xffffce69);
                    canvas.drawLine(3, 17, -4, 26, paint);
                    canvas.drawLine(-4, 26, 5, 26, paint);
                    canvas.drawLine(5, 26, -3, 36, paint);
                } else {
                    boolean snow = (code >= 71 && code <= 77) || code == 85 || code == 86;
                    if (snow) paint.setStrokeWidth(rim);
                    for (int drop = -14; drop <= 16; drop += 15) {
                        if (snow) canvas.drawCircle(drop, 29, 3, paint);
                        else canvas.drawLine(drop, 26, drop - 3, 33, paint);
                    }
                }
            }
        }
        canvas.restore();
    }

}

