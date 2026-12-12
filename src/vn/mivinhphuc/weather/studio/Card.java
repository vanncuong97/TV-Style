package vn.mivinhphuc.weather.studio;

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
import java.util.Locale;

import static vn.mivinhphuc.weather.studio.Appearance.Item.*;

final class Card {
    static final int WIDTH = 1280, HEIGHT = 720;
    private static final int DEEP = 0xff0a1929;
    private final Canvas canvas;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint type = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final float strength, edgeWidth;
    private final int edgeAlpha;
    private final Appearance style;
    private final Weather.Data data;
    private final int textColor, accent, opacity;
    private final boolean weather, calendar, stacked, detailed, minimal;
    private final float columnWidth, width, height, weatherHeight, calendarHeight;
    private final float pad, statsHeight, forecastHeight;
    private static final float GAP = 44;

    // The card layout and imported photos still use logical 1280×720 coordinates.
    // Render glyphs and icons directly into the final canvas, before JPEG compression.
    static Bitmap draw(Context context, Weather.Data data) {
        Appearance style = Config.read(context);
        Bitmap result;
        try {
            result = Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888);
        } catch (OutOfMemoryError lowMemory) {
            result = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
        }
        drawBackground(context, style.get(THEME), result);
        Canvas canvas = new Canvas(result);
        canvas.scale(result.getWidth() / (float) WIDTH, result.getHeight() / (float) HEIGHT);
        Bitmap glass = frost(result);
        try {
            new Card(canvas, style, data).overlay(glass);
        } finally {
            glass.recycle();
        }
        return result;
    }

    // A filtered, low-resolution copy softens just the area behind the glass.
    static Bitmap frost(Bitmap background) {
        return Bitmap.createScaledBitmap(background, 48, 27, true);
    }

    Card(Canvas canvas, Appearance style, Weather.Data data) {
        this.canvas = canvas;
        this.style = style;
        this.data = data;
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
        pad = minimal ? 16 : 22;
        boolean split = weather && calendar && !stacked;
        columnWidth = split ? (detailed ? 248 : (minimal ? 192 : 210)) : 256;
        width = detailed ? 2 * 248 + GAP + 2 * pad : (split ? 2 * columnWidth + GAP : columnWidth) + 2 * pad;
        weatherHeight = weather ? line(LOCATION, 26)
                + (data == null ? 68 : Math.max(line(TEMPERATURE, 64), line(SYMBOL, 62)) + line(DESCRIPTION, 30)) : 0;
        calendarHeight = calendar ? line(WEEKDAY, 26) + line(SOLAR, 58) + line(LUNAR, 31) : 0;
        statsHeight = detailed && data != null && hasStats()
                ? 19 + Math.max(line(HUMIDITY, 30), Math.max(line(RANGE, 30), line(RAIN, 30))) : 0;
        forecastHeight = detailed && data != null && data.next.length > 0 && style.on(FORECAST)
                ? 12 + line(FORECAST, 40) : 0;
        float mainHeight = stacked ? weatherHeight + calendarHeight + 28 : Math.max(weatherHeight, calendarHeight);
        height = pad * 2 + mainHeight + statsHeight + forecastHeight + (weather ? 24 : 0);
    }

    private float line(Appearance.Item item, float size) { return size * style.get(item) / 100f; }
    private boolean hasStats() {
        return (style.on(HUMIDITY) && data.humidity != null) || (style.on(RANGE) && data.range != null)
                || (style.on(RAIN) && data.rain != null);
    }

    void overlay(Bitmap frosted) {
        // Coordinates are fractions of the remaining space, so a larger card stays on screen.
        float scale = style.get(SCALE) / 100f;
        float x = 36 + (WIDTH - width * scale - 72) * style.get(X) / 1000f;
        float y = 24 + (HEIGHT - height * scale - 48) * style.get(Y) / 1000f;
        canvas.save();
        canvas.translate(x, y);
        canvas.scale(scale, scale);
        panel(frosted, x, y, scale);
        float bottom = height - pad - (weather ? 24 : 0) - statsHeight - forecastHeight;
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
        if (weather) {
            if (statsHeight > 0) drawStats(bottom);
            if (forecastHeight > 0) drawForecast(bottom + statsHeight);
            boolean stale = data != null && data.stale();
            String source = stale ? "Dữ liệu cũ  ·  Open-Meteo" : "Open-Meteo";
            label(source, pad, height - pad, width - 2 * pad, 14, stale ? 0xffffd490 : muted(), false);
        }
        canvas.restore();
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
        if (style.on(LOCATION)) {
            label("VĨNH YÊN", x, top + line(LOCATION, 13), available, line(LOCATION, 18), accent, true);
            top += line(LOCATION, 26);
        }
        if (data == null) {
            label("Chưa có dữ liệu", x, top + 24, available, 23, textColor, true);
            label("Cập nhật thời tiết", x, top + 52, available, 18, muted(), false);
            return;
        }
        float middle = Math.max(line(TEMPERATURE, 64), line(SYMBOL, 62));
        float iconSize = line(SYMBOL, 55);
        if (style.on(TEMPERATURE)) {
            label(data.temperature, x - 1, top + middle / 2, available - iconSize - 6,
                    line(TEMPERATURE, 51), textColor, true);
        }
        if (style.on(SYMBOL)) {
            float iconX = style.on(TEMPERATURE) ? x + available - iconSize / 2 : x + iconSize / 2;
            symbol(iconX, top + middle / 2, iconSize, data.code, data.isDay);
        }
        if (style.on(DESCRIPTION)) {
            label(data.description, x, top + middle + line(DESCRIPTION, 15), available,
                    line(DESCRIPTION, 22), textColor, false);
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
            VietnameseDates.Lunar lunar = VietnameseDates.lunar(date);
            label(lunar == null ? "Ngoài phạm vi lịch âm" : lunar.label(), x, top + line(LUNAR, 15),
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
    private void label(String value, float x, float y, float maxWidth, float size, int color, boolean bold) {
        if (size <= 0 || maxWidth <= 0 || value.isEmpty()) return;
        type.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        type.setTextSize(size);
        float measured = type.measureText(value);
        if (measured > maxWidth) type.setTextSize(size * maxWidth / measured);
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
    }

    private int edgeColor(int color) {
        int lightness = Color.red(color) * 299 + Color.green(color) * 587 + Color.blue(color) * 114;
        return (edgeAlpha << 24) | (lightness < 126000 ? 0x00ffffff : 0x00040910);
    }

    private void symbol(float x, float y, float size, int code, boolean day) {
        WeatherIcons.draw(canvas, x, y, size, code, day, style.get(ICON_SET), edgeWidth, edgeAlpha);
    }

    static Bitmap background(Context context, int theme) {
        Bitmap bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
        drawBackground(context, theme, bitmap);
        return bitmap;
    }

    private static void drawBackground(Context context, int theme, Bitmap bitmap) {
        Canvas c = new Canvas(bitmap);
        c.scale(bitmap.getWidth() / (float) WIDTH, bitmap.getHeight() / (float) HEIGHT);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (theme == Appearance.LOCAL || theme == Appearance.WEB || theme == Appearance.PHONE) {
            java.io.File file;
            if (theme == Appearance.PHONE) file = PhoneAlbum.current(context);
            else file = theme == Appearance.LOCAL ? Config.photo(context) : Config.webPhoto(context);
            Bitmap photo = file == null ? null : BitmapFactory.decodeFile(file.getPath());
            if (photo != null) {
                p.setFilterBitmap(true);
                c.drawBitmap(photo, null, new Rect(0, 0, WIDTH, HEIGHT), p);
                photo.recycle();
                c.drawColor(0x22000000);
                return;
            }
            theme = 0;
        }
        paintLandscape(c, p, theme);
    }

    // Draw the same scene at thumbnail resolution without decoding four full-size backgrounds.
    static Bitmap thumbnail(int theme) {
        Bitmap small = Bitmap.createBitmap(192, 108, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(small);
        canvas.scale(192f / WIDTH, 108f / HEIGHT);
        paintLandscape(canvas, new Paint(Paint.ANTI_ALIAS_FLAG), theme);
        return small;
    }

    private static void paintLandscape(Canvas c, Paint p, int theme) {
        int[][] colors = {
                {0xff173c4a, DEEP}, {0xff392959, 0xfff2a279},
                {0xff4d9e9b, 0xffdaf4cd}, {0xff0b132a, 0xff344873}
        };
        p.setShader(new LinearGradient(200, 0, 900, 680, colors[theme][0], colors[theme][1], Shader.TileMode.CLAMP));
        c.drawRect(0, 0, 1280, 720, p);
        p.setShader(null);
        if (theme == 1) {
            p.setColor(0xffffd999); c.drawCircle(925, 310, 88, p);
            ridge(c, p, 0xff695174, 420, 360, 425, 302, 475, 337, 411);
            ridge(c, p, 0xff303448, 529, 412, 520, 438, 565, 521, 486);
            ridge(c, p, 0xff192337, 635, 594, 653, 573, 648, 602, 660);
        } else if (theme == 2) {
            p.setColor(0xffffedb3); c.drawCircle(955, 215, 54, p);
            ridge(c, p, 0xff4d9e7d, 426, 394, 474, 377, 409, 372, 437);
            ridge(c, p, 0xff206750, 552, 488, 464, 543, 520, 445, 502);
            ridge(c, p, 0xff124034, 609, 560, 621, 663, 580, 549, 615);
        } else if (theme == 3) {
            p.setColor(0xffe8e8d7); c.drawCircle(960, 192, 60, p);
            p.setColor(0xff192746); c.drawCircle(984, 170, 55, p);
            p.setColor(0xffd2e7fa);
            java.util.Random stars = new java.util.Random(17);
            for (int n = 0; n < 72; n++) c.drawCircle(20 + stars.nextInt(1240), 20 + stars.nextInt(365), 0.7f + stars.nextFloat()*1.5f, p);
            ridge(c, p, 0xff202c4a, 495, 382, 457, 351, 488, 404, 514);
            ridge(c, p, 0xff111e34, 628, 570, 605, 532, 595, 551, 598);
        }
    }
    private static void ridge(Canvas c, Paint p, int color, int... y) {
        Path path = new Path(); path.moveTo(0, y[0]);
        for (int i = 1; i < y.length; i++) path.lineTo(1280f * i / (y.length - 1), y[i]);
        path.lineTo(1280, 720); path.lineTo(0, 720); path.close();
        p.setColor(color); c.drawPath(path, p);
    }
}
