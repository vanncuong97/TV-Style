package com.tvstyle.app;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

final class Weather {
    static final String LAUNCHER = "com.spocky.projengmenu";
    private static final String UUID = "cdc0271d-4af0-418c-a072-c98331e57279";
    private static final String FORECAST_OPTIONS = "&current=temperature_2m,weather_code,is_day,relative_humidity_2m"
            + ",wind_speed_10m,wind_direction_10m&wind_speed_unit=kmh"
            + "&hourly=temperature_2m,weather_code,precipitation_probability,is_day"
            + "&daily=temperature_2m_min,temperature_2m_max,precipitation_probability_max,weather_code"
            + "&timezone=Asia%2FHo_Chi_Minh&forecast_days=6";
    static final long MAX_AGE = 60 * 60 * 1000L;
    static final long REFRESH_INTERVAL = 15 * 60 * 1000L;
    // A newly confirmed location can begin while a previous connection times out.
    private static final ExecutorService WORKER = Executors.newFixedThreadPool(2);
    private static Request active;
    private static long lastAttempt = -1L;
    private static long lastStamp;

    static final class Day {
        final String label, range;
        final int code, low, high, rain;

        Day(String label, int low, int high, int code, int rain) {
            this.label = label;
            this.low = low;
            this.high = high;
            this.range = low + "–" + high + "°";
            this.code = code;
            this.rain = rain;
        }
    }

    static final class Hour {
        final int hour, temp, code, rain;
        final boolean isDay;

        Hour(int hour, int temp, int code, int rain, boolean isDay) {
            this.hour = hour;
            this.temp = temp;
            this.code = code;
            this.rain = rain;
            this.isDay = isDay;
        }
    }

    static final class Data {
        final String temperature, description, humidity, range, rain;
        final String placeKey;
        // next preserves the three-day window on existing cards; days covers the next five.
        final Day[] next, days;
        final Hour[] hours;
        final String wind;
        final int direction;
        final long fetched;
        final int code;
        final boolean isDay;

        Data(double temp, int code, boolean isDay, long fetched) {
            this(temp, code, isDay, fetched, Double.NaN, null, fetched);
        }

        Data(double temp, int code, boolean isDay, long fetched, double humidity,
                JSONObject daily, long now) {
            this(temp, code, isDay, fetched, humidity, daily, now, null, Double.NaN, Double.NaN);
        }

        Data(double temp, int code, boolean isDay, long fetched, double humidity,
                JSONObject daily, long now, JSONObject hourly, double windSpeed, double windDirection) {
            this(temp, code, isDay, fetched, humidity, daily, now, hourly, windSpeed, windDirection, null);
        }

        private Data(double temp, int code, boolean isDay, long fetched, double humidity,
                JSONObject daily, long now, JSONObject hourly, double windSpeed, double windDirection,
                String placeKey) {
            this.placeKey = placeKey;
            temperature = Conditions.temperature(temp);
            description = Conditions.label(code);
            this.code = code;
            this.fetched = fetched;
            this.isDay = isDay;
            this.humidity = percent(humidity);

            wind = windSpeed >= 0 && windSpeed <= 500 ? Math.round(windSpeed) + " km/h" : null;
            direction = windDirection >= 0 && windDirection <= 360
                    ? (int) Math.round(windDirection) % 360 : -1;
            hours = upcomingHours(hourly, now);

            // Match actual local dates, even when an offline TV reuses yesterday's forecast.
            JSONArray dates = daily == null ? null : daily.optJSONArray("time");
            String todayRange = null, todayRain = null;
            ArrayList<Day> following = new ArrayList<>(5);
            int legacyCount = 0;
            for (int offset = 0; dates != null && offset <= 5; offset++) {
                VietnameseDates.Civil date = VietnameseDates.local(now + offset * 86400000L);
                int i = indexOf(dates, iso(date));
                if (i < 0) continue;
                double low = value(daily, "temperature_2m_min", i);
                double high = value(daily, "temperature_2m_max", i);
                boolean validRange = low >= -100 && low <= high && high <= 100;
                double chance = value(daily, "precipitation_probability_max", i);
                if (offset == 0) {
                    if (validRange) todayRange = Math.round(low) + "–" + Math.round(high) + "°";
                    todayRain = percent(chance);
                } else {
                    int wmo = weatherCode(daily, i);
                    if (!validRange || wmo < 0) continue;
                    String label = date.weekday == Calendar.SUNDAY ? "CN" : "T" + date.weekday;
                    following.add(new Day(label, (int) Math.round(low), (int) Math.round(high), wmo,
                            probability(chance)));
                    if (offset <= 3) legacyCount++;
                }
            }
            range = todayRange;
            rain = todayRain;
            days = following.toArray(new Day[following.size()]);
            next = Arrays.copyOf(days, legacyCount);
        }

        private static String iso(VietnameseDates.Civil date) {
            return String.format(Locale.US, "%04d-%02d-%02d", date.year, date.month, date.day);
        }

        private static int indexOf(JSONArray times, String stamp) {
            for (int i = 0; i < times.length(); i++)
                if (stamp.equals(times.optString(i))) return i;
            return -1;
        }

        private static Hour[] upcomingHours(JSONObject hourly, long now) {
            JSONArray times = hourly == null ? null : hourly.optJSONArray("time");
            if (times == null) return new Hour[0];
            Calendar local = Calendar.getInstance(TimeZone.getTimeZone("GMT+07:00"), Locale.US);
            local.setTimeInMillis(now);
            int current = local.get(Calendar.HOUR_OF_DAY);
            String today = iso(VietnameseDates.local(now));
            String tomorrow = iso(VietnameseDates.local(now + 86400000L));
            ArrayList<Hour> future = new ArrayList<>(24);
            // Select exact ISO slots, not just hour numbers: a cached 08:00 may be yesterday's.
            for (int offset = 1; offset <= 24; offset++) {
                int h = (current + offset) % 24;
                String date = current + offset < 24 ? today : tomorrow;
                int i = indexOf(times, date + (h < 10 ? "T0" : "T") + h + ":00");
                if (i < 0) continue;
                double temp = value(hourly, "temperature_2m", i);
                int wmo = weatherCode(hourly, i);
                double day = value(hourly, "is_day", i);
                if (!(temp >= -100 && temp <= 100) || wmo < 0 || (day != 0 && day != 1)) continue;
                future.add(new Hour(h, (int) Math.round(temp), wmo,
                        probability(value(hourly, "precipitation_probability", i)), day == 1));
            }
            return future.toArray(new Hour[future.size()]);
        }

        private static double value(JSONObject series, String key, int index) {
            JSONArray values = series.optJSONArray(key);
            return values == null ? Double.NaN : values.optDouble(index, Double.NaN);
        }

        private static int weatherCode(JSONObject series, int index) {
            double code = value(series, "weather_code", index);
            return code == (int) code && code >= 0 && code <= 99 ? (int) code : -1;
        }

        private static int probability(double value) {
            return value >= 0 && value <= 100 ? (int) Math.round(value) : -1;
        }

        private static String percent(double value) {
            int n = probability(value);
            return n < 0 ? null : n + "%";
        }

        boolean stale() { long age = System.currentTimeMillis() - fetched; return age < 0 || age >= MAX_AGE; }
    }
    interface Callback { void done(boolean ok); }
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("current", 0); }
    static Data cached(Context c) {
        return cached(c, WeatherPlace.read(c));
    }

    static Data cached(Context c, WeatherPlace place) {
        if (place == null) return null;
        return fromCache(prefs(c).getAll(), place.key(), System.currentTimeMillis());
    }

    static Data fromCache(Map<String, ?> snapshot, String placeKey, long now) {
        // Unmarked data from older releases does not establish a confirmed location.
        if (placeKey == null || !placeKey.equals(snapshot.get("place"))) return null;
        if (!(snapshot.get("temperature") instanceof Integer)) return null;
        float temp = Float.intBitsToFloat((int) snapshot.get("temperature"));
        int code = snapshot.get("code") instanceof Integer ? (int) snapshot.get("code") : -1;
        boolean isDay = !Boolean.FALSE.equals(snapshot.get("day"));
        long fetched = snapshot.get("fetched") instanceof Long ? (long) snapshot.get("fetched") : 0;
        try {
            return new Data(temp, code, isDay, fetched, cachedFloat(snapshot.get("humidity")),
                    cachedSeries(snapshot.get("daily")), now, cachedSeries(snapshot.get("hourly")),
                    cachedFloat(snapshot.get("wind")), cachedFloat(snapshot.get("direction")), placeKey);
        } catch (IllegalArgumentException e) { return null; }
    }

    private static double cachedFloat(Object value) {
        return value instanceof Float ? (float) value : Double.NaN;
    }

    private static JSONObject cachedSeries(Object value) {
        if (!(value instanceof String)) return null;
        try { return new JSONObject((String) value); }
        catch (JSONException ignored) { return null; }
    }

    static File image(Context c) { return new File(c.getFilesDir(), "background.jpg"); }

    static synchronized void refresh(Context context, boolean force, Callback callback) {
        WeatherPlace place = Config.weather(context) ? WeatherPlace.read(context) : null;
        if (place == null) {
            if (callback != null) callback.done(false);
            return;
        }
        long stamp = WeatherPlace.stamp(context);
        if (active != null && active.stamp == stamp) {
            if (callback != null) active.callbacks.add(callback);
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (!force && lastStamp == stamp && lastAttempt >= 0 && now - lastAttempt < REFRESH_INTERVAL) {
            if (callback != null) callback.done(false);
            return;
        }
        lastStamp = stamp;
        lastAttempt = now;
        active = new Request(context.getApplicationContext(), place, stamp);
        if (callback != null) active.callbacks.add(callback);
        WORKER.execute(active);
    }

    private static final class Request implements Runnable {
        final Context app;
        final WeatherPlace place;
        final long stamp;
        final ArrayList<Callback> callbacks = new ArrayList<>();

        Request(Context app, WeatherPlace place, long stamp) {
            this.app = app;
            this.place = place;
            this.stamp = stamp;
        }

        private boolean current() {
            return Config.weather(app) && WeatherPlace.stamp(app) == stamp;
        }

        @Override public void run() {
            boolean success = false;
            try {
                if (!current()) return;
                JSONObject response = fetch(place);
                JSONObject json = response.getJSONObject("current");
                JSONObject daily = response.optJSONObject("daily");
                JSONObject hourly = response.optJSONObject("hourly");
                float wind = (float) json.optDouble("wind_speed_10m", Double.NaN);
                float direction = (float) json.optDouble("wind_direction_10m", Double.NaN);
                float humidity = (float) json.optDouble("relative_humidity_2m", Double.NaN);
                double t = json.getDouble("temperature_2m");
                int code = json.getInt("weather_code");
                boolean day = json.getInt("is_day") == 1;
                long time = System.currentTimeMillis();
                Data d = new Data(t, code, day, time, humidity, daily, time,
                        hourly, wind, direction, place.key());
                // WeatherPlace.save uses the same lock. Never overwrite another location's cache.
                synchronized (Weather.class) {
                    if (active != this || !current()) return;
                    if (!prefs(app).edit().putString("place", d.placeKey)
                            .putInt("temperature", Float.floatToIntBits((float)t))
                            .putInt("code", code).putBoolean("day", day).putLong("fetched", time)
                            .putFloat("humidity", humidity).putFloat("wind", wind)
                            .putFloat("direction", direction)
                            .putString("hourly", hourly == null ? null : hourly.toString())
                            .putString("daily", daily == null ? null : daily.toString()).commit())
                        throw new IOException("Không lưu được dữ liệu");
                }
                if (!current()) return;
                WallpaperExport.request(app, WallpaperExport.DATA_CHANGED);
                success = true;
            } catch (Exception ex) {
                // A connection error may contain the URL and exact coordinates.
                Log.w("TVStyle", "Không cập nhật được thời tiết");
            } finally {
                synchronized (Weather.class) {
                    if (active == this) active = null;
                }
                if (!callbacks.isEmpty()) {
                    boolean ok = success;
                    new Handler(Looper.getMainLooper()).post(() -> {
                        for (Callback callback : callbacks) callback.done(ok && current());
                    });
                }
            }
        }
    }

    private static JSONObject fetch(WeatherPlace place) throws Exception {
        URL endpoint = new URL("https://api.open-meteo.com/v1/forecast?latitude=" + place.lat
                + "&longitude=" + place.lon + FORECAST_OPTIONS);
        HttpsURLConnection connection = (HttpsURLConnection) endpoint.openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(6000);
        connection.setReadTimeout(6000);
        try {
            if (connection.getResponseCode() != 200) throw new IOException("HTTP " + connection.getResponseCode());
            try (InputStream in = connection.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] b = new byte[2048];
                for (int n; (n = in.read(b)) != -1; ) {
                    if (out.size() + n > 65536) throw new IOException("Phản hồi quá lớn");
                    out.write(b, 0, n);
                }
                return new JSONObject(new String(out.toByteArray(), StandardCharsets.UTF_8));
            }
        } finally { connection.disconnect(); }
    }
    static void publish(Context c, int reason) {
        c.sendBroadcast(new Intent("tv.projectivy.plugin.action.WALLPAPER_PROVIDER_UPDATED")
                .setPackage(LAUNCHER)
                .putExtra("tv.projectivy.plugin.extra.PROVIDER_ID", UUID)
                .putExtra("tv.projectivy.plugin.extra.UPDATE_REASON", reason));
    }
}
