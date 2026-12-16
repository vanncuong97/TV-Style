package com.tvstyle.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

import static com.tvstyle.app.Appearance.Item.*;

final class Card {
    static final int WIDTH = 1280, HEIGHT = 720;
    private static final int DEEP = 0xff0a1929;
    private final Canvas canvas;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint type = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final float strength, edgeWidth;
    private final int layout, edgeAlpha;
    private final Appearance style;
    private final Weather.Data data;
    private final WeatherPlace place;
    private final int textColor, accent, opacity;
    private final boolean weather, calendar, stacked, detailed, minimal;
    private final float columnWidth, width, height, weatherHeight, calendarHeight;
    private final float pad, statsHeight, forecastHeight, sourceHeight;
    private static final float GAP = 44;
    static final float CREDIT_HEIGHT = 17;

    // The card layout and imported photos still use logical 1280×720 coordinates.
    // Render glyphs and icons directly into the final canvas, before JPEG compression.
    static Bitmap draw(Context context, Weather.Data data) {
        Appearance style = Config.read(context);
        int theme = style.get(THEME);
        String id = Appearance.wallpaperId(theme);
        if (id != null) {
            // The mutable JPEG decode is itself the export canvas. A second 4K surface would
            // cost another 32 MiB. A half-size JPEG decode is the first fallback on smaller TVs.
            for (int sample = 1; sample <= 2; sample++) {
                Bitmap photo = decodeWallpaper(context, id, 3840 / sample, sample);
                if (photo == null) continue;
                try {
                    return drawCard(context, style, data, photo);
                } catch (OutOfMemoryError lowMemory) {
                    photo.recycle();
                }
            }
            try {
                return drawCard(context, style, data, background(context, theme));
            } catch (OutOfMemoryError exhausted) {
                // Let the service keep the previous JPEG if even the preview cannot be rendered.
                throw new IllegalStateException("Không đủ bộ nhớ để vẽ hình nền", exhausted);
            }
        }

        Bitmap result;
        try {
            result = Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888);
        } catch (OutOfMemoryError lowMemory) {
            result = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
        }
        drawBackground(context, theme, result);
        return drawCard(context, style, data, result);
    }

    private static Bitmap drawCard(Context context, Appearance style, Weather.Data data, Bitmap result) {
        Canvas canvas = new Canvas(result);
        canvas.scale(result.getWidth() / (float) WIDTH, result.getHeight() / (float) HEIGHT);
        Bitmap glass = frost(result);
        try {
            WeatherPlace place = style.weather() ? WeatherPlace.read(context) : null;
            new Card(canvas, style, place, data).overlay(glass);
        } finally {
            glass.recycle();
        }
        return result;
    }

    // A filtered, low-resolution copy softens just the area behind the glass.
    static Bitmap frost(Bitmap background) {
        return Bitmap.createScaledBitmap(background, 48, 27, true);
    }

    Card(Canvas canvas, Appearance style, WeatherPlace place, Weather.Data readings) {
        this.canvas = canvas;
        this.style = style;
        this.place = place;
        // A selection can change between reading the cache and drawing a frame.
        boolean matches = readings != null && place != null
                && (readings.placeKey == null || place.key().equals(readings.placeKey));
        data = matches ? readings : null;
        weather = style.weather();
        calendar = style.calendar();
        detailed = style.detail();
        stacked = style.get(LAYOUT) == Appearance.VERTICAL && weather && calendar;
        minimal = style.get(LAYOUT) == Appearance.MINIMAL;
        textColor = 0xff000000 | style.get(COLOR);
        accent = COLOR.initial == style.get(COLOR) ? 0xff9fefdc : textColor;
        opacity = style.get(style.opacity());
        strength = style.get(SHARPNESS) / 100f;
        float transparency = 1f - opacity / 100f;
        // Ease the edge in as the panel fades. No abrupt change at 55% opacity.
        edgeWidth = strength * (1.65f + 1.85f * transparency);
        edgeAlpha = Math.round((.38f + .62f * strength) * (124 + 122 * transparency));
        type.setStrokeJoin(Paint.Join.ROUND);
        layout = style.get(LAYOUT);
        pad = minimal || layout == Appearance.STRIP ? 16 : layout == Appearance.CENTERED ? 18 : 22;
        boolean split = weather && calendar && !stacked;
        float placeHeight = place == null ? 0 : line(LOCATION, 26);
        weatherHeight = weather ? placeHeight
                + (data == null ? 68 : Math.max(line(TEMPERATURE, 64), line(SYMBOL, 62)) + line(DESCRIPTION, 30)) : 0;
        calendarHeight = calendar ? line(WEEKDAY, 26) + line(SOLAR, 58) + line(LUNAR, 31) : 0;
        statsHeight = detailed && data != null && hasStats()
                ? 19 + Math.max(line(HUMIDITY, 30), Math.max(line(RANGE, 30), line(RAIN, 30))) : 0;
        boolean future = detailed && data != null && data.next.length > 0 && style.on(FORECAST);
        forecastHeight = !future ? 0 : layout == Appearance.OUTLOOK
                ? 30 + line(FORECAST, 45) * data.next.length : 12 + line(FORECAST, 40);
        sourceHeight = weather && data != null && layout != Appearance.STRIP ? CREDIT_HEIGHT : 0;
        float mainHeight, insideWidth;
        switch (layout) {
            case Appearance.STRIP:
                columnWidth = stripWeatherWidth();
                insideWidth = columnWidth + (calendar ? 270 : 0) + (split ? 36 : 0);
                mainHeight = Math.max(stripWeatherHeight(), shortDateHeight());
                break;
            case Appearance.BIG_DATE:
                columnWidth = calendar ? (style.on(SOLAR) ? 312 : 212) : 0;
                insideWidth = columnWidth + (weather ? 230 : 0) + (split ? GAP : 0);
                mainHeight = Math.max(weatherHeight, largeDateHeight());
                break;
            case Appearance.CENTERED:
                columnWidth = insideWidth = 246;
                mainHeight = centeredWeatherHeight() + centeredDateHeight() + (split ? 20 : 0);
                break;
            case Appearance.OUTLOOK:
                columnWidth = 278;
                insideWidth = columnWidth + (future ? GAP + 198 : 0);
                if (!future && statsHeight > 0) insideWidth = 520;
                mainHeight = Math.max(weatherHeight + (split ? 22 : 0) + shortDateHeight(), forecastHeight);
                break;
            default:
                columnWidth = split ? (detailed ? 248 : (minimal ? 192 : 218)) : 256;
                insideWidth = detailed ? 2 * 248 + GAP : (split ? 2 * columnWidth + GAP : columnWidth);
                mainHeight = stacked ? weatherHeight + calendarHeight + 28 : Math.max(weatherHeight, calendarHeight);
                mainHeight += forecastHeight;
        }
        width = insideWidth + 2 * pad;
        height = 2 * pad + mainHeight + statsHeight + sourceHeight;
    }

    private float line(Appearance.Item item, float size) { return size * style.get(item) / 100f; }
    private boolean hasStats() {
        return (style.on(HUMIDITY) && data.humidity != null) || (style.on(RANGE) && data.range != null)
                || (style.on(RAIN) && data.rain != null);
    }

    void align(Paint.Align align) { type.setTextAlign(align); }

    void overlay(Bitmap frosted) {
        if (style.widget() != 0) {
            new WidgetCard(this, canvas, style, place, data).draw(frosted);
            return;
        }
        // Coordinates are fractions of the remaining space, so a larger card stays on screen.
        float scale = style.get(SCALE) / 100f;
        float x = 36 + (WIDTH - width * scale - 72) * style.get(X) / 1000f;
        float y = 24 + (HEIGHT - height * scale - 48) * style.get(Y) / 1000f;
        canvas.save();
        canvas.translate(x, y);
        canvas.scale(scale, scale);
        panel(frosted, x, y, scale);
        float bottom = height - pad - sourceHeight - statsHeight
                - (layout == Appearance.DETAIL ? forecastHeight : 0);
        switch (layout) {
            case Appearance.STRIP: drawStrip(bottom); break;
            case Appearance.BIG_DATE: drawLargeDate(bottom); break;
            case Appearance.CENTERED: drawCentered(); break;
            case Appearance.OUTLOOK: drawOutlook(bottom); break;
            default: drawClassic(bottom);
        }
        if (statsHeight > 0) drawStats(bottom);
        if (layout == Appearance.DETAIL && forecastHeight > 0) drawForecast(bottom + statsHeight);
        if (sourceHeight > 0)
            drawCredit(width - pad, height - pad, width - 2 * pad, muted(), 0xffffd490);
        canvas.restore();
    }

    // Static Projectivy images carry a short URL. Keep the freshness warning distinct.
    void drawCredit(float right, float y, float available, int color, int warning) {
        drawCredit(right, y, available, color, warning, Paint.Align.RIGHT);
    }

    void drawCredit(float x, float y, float available, int color, int warning, Paint.Align alignment) {
        boolean stale = data.stale();
        // Compensate for small cards without growing the footer at normal or large sizes.
        float scale = style.get(SCALE) / 100f;
        float size = Math.min(13f, Math.max(11f, 9f / scale));
        // A transparent panel can put white text on a white photo even at zero sharpness.
        if (opacity < 40)
            type.setShadowLayer(1.45f, 0, 0, 0xe0000000 | (edgeColor(color) & 0x00ffffff));
        align(alignment);
        float used = label("open-meteo.com", x, y, stale ? available - 80 : available,
                size, color, false);
        if (stale) {
            // Keep the URL aligned with its column when the warning appears.
            boolean left = alignment == Paint.Align.LEFT;
            label(left ? "·  Dữ liệu cũ" : "Dữ liệu cũ  ·", x + (left ? used + 5 : -used - 5),
                    y, available - used - 5, 13, warning, false);
        }
        align(Paint.Align.LEFT);
        if (opacity < 40) type.clearShadowLayer();
    }

    private void drawClassic(float bottom) {
        if (weather) {
            float start = stacked ? pad : (bottom + pad - weatherHeight) / 2;
            drawWeather(pad, start, calendar ? columnWidth : width - 2 * pad);
        }
        if (calendar) {
            float left = pad, top = (bottom + pad - calendarHeight) / 2;
            if (stacked) {
                top = pad + weatherHeight + 28;
                rule(pad, top - 14, width - pad, top - 14);
            } else if (weather) {
                left += columnWidth + GAP;
                rule(width / 2, pad + 3, width / 2, bottom - 3);
            }
            drawCalendar(left, top);
        }
    }

    private void panel(Bitmap frosted, float x, float y, float scale) {
        if (opacity == 0) return;
        float radius = style.get(RADIUS);
        RectF box = new RectF(0, 0, width, height);
        Path mask = new Path();
        mask.addRoundRect(box, radius, radius, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(mask);
        if (opacity < 100) {
            paint.setAlpha(Math.min(255, opacity * 5));
            canvas.drawBitmap(frosted, null, new RectF(-x / scale, -y / scale,
                    (WIDTH - x) / scale, (HEIGHT - y) / scale), paint);
        }
        paint.setAlpha(Math.round(255 * opacity / 100f));
        paint.setShader(new LinearGradient(0, 0, width, height,
                0xff112735, 0xff050c17, Shader.TileMode.CLAMP));
        canvas.drawRect(box, paint);
        paint.setShader(null);
        paint.setColor(Color.argb(opacity / 2, 225, 245, 255));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.5f);
        canvas.drawRoundRect(box, radius, radius, paint);
        paint.setStyle(Paint.Style.FILL);
        canvas.restore();
    }

    private void rule(float x1, float y1, float x2, float y2) {
        paint.setColor(0x4489b7bf);
        paint.setStrokeWidth(1.4f);
        canvas.drawLine(x1, y1, x2, y2, paint);
    }

    private int muted() {
        return (textColor & 0x00ffffff) | ((255 - Math.round(.41f * opacity)) << 24);
    }

    private void drawWeather(float x, float top, float available) {
        if (place == null) {
            label("Chọn địa điểm", x, top + 20, available, 23, textColor, true);
            label("Mở TV Style", x, top + 49, available, 18, accent, false);
            return;
        }
        if (style.on(LOCATION)) {
            label(place.fullName().toUpperCase(Locale.ROOT), x, top + line(LOCATION, 13), available,
                    line(LOCATION, 18), accent, true);
            top += line(LOCATION, 26);
        }
        if (data == null) {
            label("Chưa có dữ liệu", x, top + 24, available, 23, textColor, true);
            label("Cập nhật thời tiết", x, top + 52, available, 18, muted(), false);
            return;
        }
        float middle = Math.max(line(TEMPERATURE, 64), line(SYMBOL, 62));
        drawReading(x, top + middle / 2, available, line(TEMPERATURE, 51), line(SYMBOL, 55));
        if (style.on(DESCRIPTION)) {
            label(data.description, x, top + middle + line(DESCRIPTION, 15), available,
                    line(DESCRIPTION, 22), textColor, false);
        }
    }

    // Keep related values together. Reserve a real gap before fitting a long or enlarged reading.
    private void drawReading(float x, float y, float available, float font, float iconSize) {
        float iconX = x + iconSize / 2;
        if (font > 0) {
            boolean horizontal = layout == Appearance.HORIZONTAL;
            boolean classic = layout == Appearance.MINIMAL || layout == Appearance.DETAIL;
            float smaller = Math.min(font, iconSize);
            float gap = classic ? 6 : Math.max(12, Math.min(26, smaller * .46f));
            float reserve = iconSize > 0 ? gap : 0;
            float textX = x - 1;
            float textWidth = label(data.temperature, textX, y, available - iconSize - reserve,
                    font, textColor, true);
            float rightLimit = x + available - iconSize / 2;
            if (layout == Appearance.DETAIL) gap = Math.max(6, smaller * .25f);
            if (horizontal) gap = Math.max(gap, Math.min(52, smaller));
            iconX = layout == Appearance.MINIMAL ? rightLimit
                    : Math.min(rightLimit, textX + textWidth + gap + iconSize / 2);
        }
        if (iconSize > 0) symbol(iconX, y, iconSize, data.code, data.isDay);
    }

    private String lunarText(VietnameseDates.Civil date) {
        VietnameseDates.Lunar lunar = VietnameseDates.lunar(date);
        return lunar == null ? "Ngoài phạm vi lịch âm" : lunar.label();
    }

    // A shallow strip with separate columns for the reading, the place and the dates.
    private float stripReadingWidth() {
        if (!weather || data == null) return 0;
        float value = style.on(TEMPERATURE) ? line(TEMPERATURE, 100) : 0;
        return value + line(SYMBOL, 47) + (value > 0 && style.on(SYMBOL) ? 24 : 0);
    }

    private float stripWeatherWidth() {
        if (!weather) return 0;
        if (data == null) return 232;
        float reading = stripReadingWidth();
        return (reading > 0 ? reading + 17 : 0) + 171;
    }

    private float stripInfoHeight() {
        return line(LOCATION, 23) + line(DESCRIPTION, 26) + CREDIT_HEIGHT;
    }

    private float stripWeatherHeight() {
        if (!weather || data == null) return weatherHeight;
        return Math.max(stripInfoHeight(), Math.max(line(TEMPERATURE, 54), line(SYMBOL, 52)));
    }

    private float shortDateHeight() {
        return calendar ? Math.max(line(WEEKDAY, 28), line(SOLAR, 34)) + line(LUNAR, 26) : 0;
    }

    private void drawShortDate(float x, float top, float space) {
        VietnameseDates.Civil date = VietnameseDates.local(System.currentTimeMillis());
        float row = Math.max(line(WEEKDAY, 28), line(SOLAR, 34));
        if (style.on(WEEKDAY)) {
            float max = style.on(SOLAR) ? space * .39f : space;
            float used = label(date.weekdayLabel(), x, top + row / 2, max, line(WEEKDAY, 19), accent, true);
            if (style.on(SOLAR)) label(date.dateLabel(), x + used + 12, top + row / 2,
                    space - used - 12, line(SOLAR, 23), textColor, true);
        } else if (style.on(SOLAR)) {
            label(date.dateLabel(), x, top + row / 2, space, line(SOLAR, 23), textColor, true);
        }
        if (style.on(LUNAR)) label(lunarText(date), x, top + row + line(LUNAR, 13),
                space, line(LUNAR, 18), muted(), false);
    }

    private void drawStrip(float bottom) {
        float mid = (bottom + pad) / 2;
        if (weather) {
            if (data == null) drawWeather(pad, mid - weatherHeight / 2, columnWidth);
            else {
                float reading = stripReadingWidth(), x = pad, y = mid - stripInfoHeight() / 2;
                if (reading > 0) {
                    drawReading(x, mid, reading, line(TEMPERATURE, 43), line(SYMBOL, 47));
                    x += reading + 17;
                }
                if (style.on(LOCATION)) {
                    label(place.fullName().toUpperCase(Locale.ROOT), x, y + line(LOCATION, 11.5f), 171,
                            line(LOCATION, 16), accent, true);
                    y += line(LOCATION, 23);
                }
                if (style.on(DESCRIPTION)) {
                    label(data.description, x, y + line(DESCRIPTION, 13), 171,
                            line(DESCRIPTION, 19), textColor, false);
                    y += line(DESCRIPTION, 26);
                }
                drawCredit(x + 171, y + CREDIT_HEIGHT / 2, 171, muted(), 0xffffd490);
            }
        }
        if (calendar) {
            float left = width - pad - 270;
            if (weather) rule(left - 18, pad, left - 18, bottom);
            drawShortDate(left, mid - shortDateHeight() / 2, 270);
        }
    }

    // A calendar leaf with a large day and the month, weekday and lunar date alongside.
    private float dateNotesHeight() {
        return line(WEEKDAY, 27) + line(SOLAR, 34) + line(LUNAR, 27);
    }

    private float largeDateHeight() {
        return calendar ? Math.max(line(SOLAR, 108), dateNotesHeight()) : 0;
    }

    private void drawLargeDate(float bottom) {
        float mid = (bottom + pad) / 2;
        if (calendar) {
            VietnameseDates.Civil date = VietnameseDates.local(System.currentTimeMillis());
            float left = pad, top = mid - dateNotesHeight() / 2, space = columnWidth;
            if (style.on(SOLAR)) {
                float days = Math.min(124, line(SOLAR, 104));
                float used = label(String.format(Locale.ROOT, "%02d", date.day), left - 2, mid,
                        days, line(SOLAR, 86), accent, true);
                left += used + 14;
                space -= used + 14;
            }
            if (style.on(WEEKDAY)) {
                label(date.weekdayLabel().toUpperCase(Locale.ROOT), left, top + line(WEEKDAY, 13.5f),
                        space, line(WEEKDAY, 17), accent, true);
                top += line(WEEKDAY, 27);
            }
            if (style.on(SOLAR)) {
                label("Tháng " + date.month + " · " + date.year, left, top + line(SOLAR, 17),
                        space, line(SOLAR, 23), textColor, true);
                top += line(SOLAR, 34);
            }
            if (style.on(LUNAR)) label(lunarText(date), left, top + line(LUNAR, 13.5f),
                    space, line(LUNAR, 17), muted(), false);
        }
        if (weather) {
            float left = width - pad - 230;
            if (calendar) rule(left - GAP / 2, pad + 2, left - GAP / 2, bottom - 2);
            drawWeather(left, mid - weatherHeight / 2, 230);
        }
    }

    private float centeredWeatherHeight() {
        if (!weather || data == null) return weatherHeight;
        return line(LOCATION, 24) + line(SYMBOL, 64) + line(TEMPERATURE, 70) + line(DESCRIPTION, 28);
    }

    private float centeredDateHeight() {
        return calendar ? line(WEEKDAY, 24) + line(SOLAR, 40) + line(LUNAR, 28) : 0;
    }

    private void centered(String text, float y, float size, int color, boolean bold) {
        type.setTextAlign(Paint.Align.CENTER);
        label(text, width / 2, y, width - 2 * pad, size, color, bold);
        type.setTextAlign(Paint.Align.LEFT);
    }

    private void drawCentered() {
        float y = pad;
        if (weather) {
            if (place != null && style.on(LOCATION)) {
                float h = line(LOCATION, data == null ? 26 : 24);
                centered(place.fullName().toUpperCase(Locale.ROOT), y + h / 2, line(LOCATION, 17), accent, true);
                y += h;
            }
            if (data == null) {
                centered(place == null ? "Chọn địa điểm" : "Chưa có dữ liệu", y + 20, 23, textColor, true);
                centered(place == null ? "Mở TV Style" : "Cập nhật thời tiết", y + 49, 18, muted(), false);
                y += 68;
            } else {
                if (style.on(SYMBOL)) {
                    symbol(width / 2, y + line(SYMBOL, 32), line(SYMBOL, 53), data.code, data.isDay);
                    y += line(SYMBOL, 64);
                }
                if (style.on(TEMPERATURE)) {
                    centered(data.temperature, y + line(TEMPERATURE, 35), line(TEMPERATURE, 59), textColor, true);
                    y += line(TEMPERATURE, 70);
                }
                if (style.on(DESCRIPTION)) {
                    centered(data.description, y + line(DESCRIPTION, 14), line(DESCRIPTION, 20), textColor, false);
                    y += line(DESCRIPTION, 28);
                }
            }
        }
        if (!calendar) return;
        if (weather) {
            rule(width * .27f, y + 10, width * .73f, y + 10);
            y += 20;
        }
        VietnameseDates.Civil date = VietnameseDates.local(System.currentTimeMillis());
        if (style.on(WEEKDAY)) {
            centered(date.weekdayLabel().toUpperCase(Locale.ROOT), y + line(WEEKDAY, 12),
                    line(WEEKDAY, 16), accent, true);
            y += line(WEEKDAY, 24);
        }
        if (style.on(SOLAR)) {
            centered(date.dateLabel(), y + line(SOLAR, 20), line(SOLAR, 30), textColor, true);
            y += line(SOLAR, 40);
        }
        if (style.on(LUNAR)) centered(lunarText(date), y + line(LUNAR, 14),
                line(LUNAR, 19), accent, false);
    }

    // Put the date below today's weather and give each upcoming day its own line.
    private void drawOutlook(float bottom) {
        float mid = (bottom + pad) / 2;
        float block = weatherHeight + shortDateHeight() + (weather && calendar ? 22 : 0);
        float top = mid - block / 2;
        float available = forecastHeight > 0 ? columnWidth : width - 2 * pad;
        if (weather) {
            drawWeather(pad, top, available);
            top += weatherHeight;
        }
        if (calendar) {
            if (weather) {
                rule(pad, top + 11, pad + available, top + 11);
                top += 22;
            }
            drawShortDate(pad, top, available);
        }
        if (forecastHeight == 0) return;
        float left = pad + columnWidth + GAP;
        float right = width - pad;
        float y = mid - forecastHeight / 2;
        rule(left - GAP / 2, pad + 1, left - GAP / 2, bottom - 1);
        label("DỰ BÁO", left, y + 12, right - left, 16, accent, true);
        y += 30;
        float rowHeight = line(FORECAST, 45);
        float icon = line(FORECAST, 31);
        for (Weather.Day day : data.next) {
            float cy = y + rowHeight / 2;
            label(day.label, left, cy, 40, line(FORECAST, 18), textColor, true);
            symbol(left + 65, cy, icon, day.code, true);
            type.setTextAlign(Paint.Align.RIGHT);
            label(day.range, right, cy, right - left - 96, line(FORECAST, 20), textColor, true);
            type.setTextAlign(Paint.Align.LEFT);
            y += rowHeight;
        }
    }

    private void drawCalendar(float x, float top) {
        VietnameseDates.Civil date = VietnameseDates.local(System.currentTimeMillis());
        if (style.on(WEEKDAY)) {
            label(date.weekdayLabel().toUpperCase(Locale.ROOT), x, top + line(WEEKDAY, 13), columnWidth,
                    line(WEEKDAY, 18), accent, true);
            top += line(WEEKDAY, 26);
        }
        if (style.on(SOLAR)) {
            label(date.dateLabel(), x, top + line(SOLAR, 29), columnWidth, line(SOLAR, 34), textColor, true);
            top += line(SOLAR, 58);
        }
        if (style.on(LUNAR)) {
            label(lunarText(date), x, top + line(LUNAR, 15),
                    columnWidth, line(LUNAR, 21), accent, false);
        }
    }

    private void drawStats(float top) {
        rule(pad, top + 9, width - pad, top + 9);
        String[] values = {data.range, data.humidity, data.rain};
        String[] labels = {"Hôm nay ", "Độ ẩm ", "Mưa "};
        Appearance.Item[] items = {RANGE, HUMIDITY, RAIN};
        int count = 0;
        for (int i = 0; i < items.length; i++) if (values[i] != null && style.on(items[i])) count++;
        float span = (width - pad * 2) / count, x = pad;
        for (int i = 0; i < items.length; i++) {
            if (values[i] == null || !style.on(items[i])) continue;
            label(labels[i] + values[i], x, top + (statsHeight+18)/2, span - 13,
                    line(items[i], 18), textColor, false);
            x += span;
        }
    }

    private void drawForecast(float top) {
        float span = (width - pad * 2) / data.next.length;
        float middle = top + (forecastHeight + 10) / 2;
        float icon = line(FORECAST, 29);
        float x = pad;
        for (Weather.Day day : data.next) {
            label(day.label, x, middle, 36, line(FORECAST, 18), accent, true);
            symbol(x + 41 + icon/2, middle, icon, day.code, true);
            label(day.range, x + 49 + icon, middle, span - 53 - icon, line(FORECAST, 19), textColor, true);
            x += span;
        }
    }

    // Draw the edge and the fill on the same baseline. Neither pass blurs the glyphs.
    // Keep the outline narrow enough to leave Vietnamese accent marks and counters open.
    float label(String value, float x, float y, float maxWidth, float size, int color, boolean bold) {
        if (size <= 0 || maxWidth <= 0 || value.isEmpty()) return 0;
        type.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        type.setTextSize(size);
        float measured = type.measureText(value);
        if (measured > maxWidth) {
            type.setTextSize(size * maxWidth / measured);
            measured = type.measureText(value);
        }
        float baseline = y - (type.ascent() + type.descent()) * .5f;
        float em = type.getTextSize();
        if (strength > 0) {
            type.setStyle(Paint.Style.STROKE);
            type.setColor(edgeColor(color));
            type.setStrokeWidth(Math.min(1.55f, em / 19f) * edgeWidth);
            canvas.drawText(value, x, baseline, type);
        }
        // A small amount of extra ink makes fine strokes survive a bright background.
        type.setColor(color);
        type.setStyle(strength > 0 ? Paint.Style.FILL_AND_STROKE : Paint.Style.FILL);
        type.setStrokeWidth(Math.min(.88f, em * (bold ? .018f : .033f)) * strength);
        canvas.drawText(value, x, baseline, type);
        return measured;
    }

    private int edgeColor(int color) {
        int lightness = Color.red(color) * 299 + Color.green(color) * 587 + Color.blue(color) * 114;
        return (edgeAlpha << 24) | (lightness < 126000 ? 0x00ffffff : 0x00040910);
    }

    void symbol(float x, float y, float size, int code, boolean day) {
        WeatherIcons.draw(canvas, x, y, size, code, day, style.get(ICON_SET), edgeWidth, edgeAlpha);
    }

    private static Bitmap decodeWallpaper(Context context, String asset, int width, int sample) {
        try (InputStream input = context.getAssets().open("wallpapers/" + asset + ".jpg")) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inMutable = true;
            options.inPreferredConfig = Bitmap.Config.ARGB_8888;
            options.inScaled = false;
            options.inSampleSize = sample;
            Bitmap bitmap = BitmapFactory.decodeStream(input, null, options);
            if (bitmap == null) return null;
            if (!bitmap.isMutable() || bitmap.getConfig() != Bitmap.Config.ARGB_8888
                    || bitmap.getWidth() != width || bitmap.getHeight() != width * 9 / 16) {
                bitmap.recycle();
                return null;
            }
            // Asset pixels are already in the preview or export coordinate space.
            bitmap.setDensity(Bitmap.DENSITY_NONE);
            return bitmap;
        } catch (IOException | OutOfMemoryError unavailable) {
            return null;
        }
    }

    static Bitmap background(Context context, int theme) {
        String id = Appearance.wallpaperId(theme);
        if (id != null) {
            Bitmap preview = decodeWallpaper(context, id + "-preview", WIDTH, 1);
            if (preview != null) return preview;
        }
        Bitmap bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
        drawBackground(context, theme, bitmap);
        return bitmap;
    }

    private static void drawBackground(Context context, int theme, Bitmap bitmap) {
        Canvas canvas = new Canvas(bitmap);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        if (Appearance.personal(theme)) {
            java.io.File file = theme == Appearance.PHONE ? PhoneAlbum.current(context)
                    : theme == Appearance.LOCAL ? Config.photo(context) : Config.webPhoto(context);
            Bitmap photo = file == null ? null : BitmapFactory.decodeFile(file.getPath());
            if (photo != null) {
                canvas.drawBitmap(photo, null, new Rect(0, 0, bitmap.getWidth(), bitmap.getHeight()), p);
                photo.recycle();
                canvas.drawColor(0x22000000);
                return;
            }
        }
        // Preserve the saved selection if a personal file is temporarily unavailable.
        canvas.drawColor(DEEP);
    }

    static Bitmap thumbnail(Context context, int theme) {
        String id = Appearance.wallpaperId(theme);
        return id == null ? null : decodeWallpaper(context, id + "-mini", 192, 1);
    }
}
