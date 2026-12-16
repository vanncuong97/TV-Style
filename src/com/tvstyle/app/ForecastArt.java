package com.tvstyle.app;

import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;

import static com.tvstyle.app.Appearance.Item.*;

/** The forecast bands of designs 17–20. All coordinates are local to the band. */
final class ForecastArt {
    private static final String[] WEEK = {"CN", "T2", "T3", "T4", "T5", "T6", "T7"};
    private static final int WARM = 0xffffb581, COOL = 0xff8cd7ff;
    private static final int SUN = 0xffffd48b, WATER = 0xff6bdeeb;

    private ForecastArt() {}

    static void draw(WidgetCard a, int n, float w, float h) {
        if (!a.s.on(FORECAST) || w <= 0 || h <= 0) return;
        float size = a.s.get(FORECAST) / 100f;
        boolean hourly = n == 20;
        if (hourly ? a.d.hours.length == 0 : a.d.days.length == 0) {
            a.center(hourly ? "Chưa có dự báo theo giờ" : "Chưa có dự báo theo ngày",
                    w / 2, h / 2, w - 8, 18 * size, a.muted, false);
        } else if (hourly) {
            hourly(a, w, h, size);
        } else if (n == 19) {
            extrema(a, w, h, size);
        } else {
            columns(a, n == 18, w, h, size);
        }
    }

    private static void columns(WidgetCard a, boolean wet, float w, float h, float size) {
        Weather.Day[] days = a.d.days;
        int count = Math.min(days.length, wet ? 4 : 5);
        boolean showRain = false;
        if (wet && a.s.on(RAIN)) {
            for (int i = 0; i < count; i++) showRain |= days[i].rain >= 0;
        }
        float step = w / count;
        float iconSize = Math.min(h * (showRain ? .255f : .39f),
                (showRain ? 27 : 36) * size * a.s.get(SYMBOL) / 100f);
        for (int i = 0; i < count; ++i) {
            Weather.Day day = days[i];
            float x = (i + .5f) * step;
            if (i != 0) a.rule(i * step, 8, i * step, h - 8, wet ? 0x27ffffff : 0x231e3141, 1);
            float dayY = h * (iconSize > 0 ? .14f : .24f);
            float tempY = h * (showRain ? .65f : .83f);
            if (iconSize == 0) tempY -= .12f * h;
            a.center(day.label, x, dayY, step - 8, 17 * size, a.muted, true);
            if (iconSize > 0) a.icon(x, (dayY + tempY) / 2, iconSize, day.code, true);
            if (wet) {
                a.center(day.range, x, tempY, step - 10, 18 * size, a.ink, true);
                if (showRain && day.rain >= 0)
                    a.center("Mưa " + day.rain + "%", x, tempY + h * .225f, step - 8,
                            Math.min(20, 16 * size * a.s.get(RAIN) / 100f), COOL, true);
            } else {
                float span = Math.min(100, step);
                a.center(day.high + "°", x - span * .22f, tempY, span * .41f, 20 * size, a.ink, true);
                a.center(day.low + "°", x + span * .22f, tempY, span * .41f, 18 * size, a.muted, false);
            }
        }
    }

    // Keep high and low readings on a shared scale. Labels sit outside the two
    // lines so that a day with equal minimum and maximum still has two legible values.
    private static void extrema(WidgetCard a, float w, float h, float size) {
        Weather.Day[] days = a.d.days;
        int count = Math.min(5, days.length);
        int low = days[0].low, high = days[0].high;
        for (int i = 1; i < count; ++i) {
            low = Math.min(low, days[i].low);
            high = Math.max(high, days[i].high);
        }
        float cell = w / count;
        float icon = Math.min(h * .21f, 28 * size * a.s.get(SYMBOL) / 100f);
        float top = h * .35f, end = h * (icon > 0 ? .59f : .79f);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        float[] warm = new float[count], cool = new float[count];
        for (int i = 0; i < count; ++i) {
            Weather.Day d = days[i];
            float x = cell * (i + .5f);
            warm[i] = at(d.high, low, high, top, end);
            cool[i] = at(d.low, low, high, top, end);
            a.rule(x, h * .17f, x, h * .77f, 0x24ffffff, 1);
            if (i > 0 && consecutive(days[i - 1], d)) {
                a.rule(x - cell, warm[i - 1], x, warm[i], WARM, 2.3f);
                a.rule(x - cell, cool[i - 1], x, cool[i], COOL, 2.3f);
            }
        }
        for (int i = 0; i < count; ++i) {
            Weather.Day d = days[i];
            float x = cell * (i + .5f);
            a.center(d.label, x, h * .082f, cell - 6, 16 * size, a.ink, true);
            tag(a, paint, x, warm[i], d.high, size, WARM, -1);
            tag(a, paint, x, cool[i], d.low, size, COOL, 1);
            if (icon > 0) a.icon(x, h * .89f, icon, d.code, true);
        }
    }

    private static boolean consecutive(Weather.Day first, Weather.Day second) {
        for (int i = 0; i < WEEK.length; i++)
            if (WEEK[i].equals(first.label)) return WEEK[(i + 1) % WEEK.length].equals(second.label);
        return false;
    }

    private static float at(int value, int low, int high, float top, float bottom) {
        return high == low ? (top + bottom) / 2 : top + (bottom - top) * (high - value) / (high - low);
    }

    private static void tag(WidgetCard a, Paint p, float x, float y, int value, float size, int color, int side) {
        p.setColor(color);
        a.c.drawCircle(x, y, 3.7f, p);
        a.center(value + "°", x, y + side * 15, 78, 17 * size, color, true);
    }

    // Retain missing slots rather than implying a continuous reading. The
    // temperature trace and percentage columns use separate vertical scales.
    private static void hourly(WidgetCard a, float w, float h, float size) {
        Weather.Hour[] hours = a.d.hours;
        int first = hours[0].hour, last = 0, min = hours[0].temp, max = min;
        Weather.Hour[] slot = new Weather.Hour[24];
        boolean rain = false;
        for (Weather.Hour t : hours) {
            int i = (t.hour - first + 24) % 24;
            slot[i] = t;
            last = Math.max(last, i);
            min = Math.min(min, t.temp);
            max = Math.max(max, t.temp);
            rain |= t.rain >= 0 && a.s.on(RAIN);
        }
        float margin = 34, dx = last == 0 ? 0 : (w - 2 * margin) / last;
        float origin = last == 0 ? w / 2 : margin;
        float end = h * (rain ? .35f : .70f), base = h * .80f;
        float barW = Math.min(20, dx == 0 ? 20 : .52f * dx);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Path line = new Path();
        boolean[] marked = new boolean[24];
        int ticks = Math.min(last, 6);
        // Rounding tick indices can put two labels one slot closer on partial days.
        while (ticks > 1 && (last / ticks) * dx < 64) --ticks;
        for (int i = 0; i <= ticks; i++) {
            int index = ticks == 0 ? 0 : Math.round(i * last / (float)ticks);
            marked[index] = true;
            float x = origin + index * dx;
            a.rule(x, 6, x, base, 0x26ffffff, 1);
            int hour = (first + index) % 24;
            a.center((hour < 10 ? "0" : "") + hour + "h", x, h * .91f, 64, 16 * size, a.muted, true);
        }
        a.rule(0, base, w, base, 0x50adbaca, 1);
        p.setShader(new LinearGradient(0, h * .56f, 0, base, WATER, 0xff388ac9, Shader.TileMode.CLAMP));
        for (int i = 0; i <= last; i++) {
            Weather.Hour t = slot[i];
            if (t == null) continue;
            float x = origin + dx * i, y = at(t.temp, min, max, h * .21f, end);
            if (i == 0 || slot[i - 1] == null) line.moveTo(x, y);
            else line.lineTo(x, y);
            if (rain && t.rain > 0)
                a.c.drawRoundRect(x - barW / 2, base - .24f * h * t.rain / 100f,
                        x + barW / 2, base, 2, 2, p);
        }
        p.setShader(null);
        p.setColor(SUN);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(2.5f);
        a.c.drawPath(line, p);
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i <= last; i++) {
            Weather.Hour t = slot[i];
            if (t == null) continue;
            float x = origin + dx * i, y = at(t.temp, min, max, h * .21f, end);
            a.c.drawCircle(x, y, marked[i] ? 3.9f : 2.2f, p);
            if (!marked[i]) continue;
            a.center(t.temp + "°", x, y - 17, 62, 17 * size, SUN, true);
            if (rain && t.rain >= 0)
                a.center(t.rain + "%", x, h * .47f, 62, Math.min(19, 15 * size * a.s.get(RAIN) / 100f), WATER, true);
        }
    }
}

