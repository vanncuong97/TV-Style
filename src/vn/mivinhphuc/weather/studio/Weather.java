package vn.mivinhphuc.weather.studio;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.AtomicFile;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import android.graphics.Bitmap;

final class Weather {
    static final String LAUNCHER = "com.spocky.projengmenu";
    private static final String UUID = "ecc88076-b8ae-4c37-b7aa-4635d593a8d1";
    static final String URL_TEXT = "https://api.open-meteo.com/v1/forecast?latitude=21.3089&longitude=105.6049"
            + "&current=temperature_2m,weather_code,is_day,relative_humidity_2m"
            + "&daily=temperature_2m_min,temperature_2m_max,precipitation_probability_max,weather_code"
            + "&timezone=Asia%2FHo_Chi_Minh&forecast_days=4";
    static final long MAX_AGE = 60 * 60 * 1000L;
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    private static boolean busy;
    private static long lastAttempt = -1L;

    static final class Day {
        final String label, range;
        final int code;

        Day(String label, String range, int code) {
            this.label = label;
            this.range = range;
            this.code = code;
        }
    }

    static final class Data {
        final String temperature, description, humidity, range, rain;
        final Day[] next;
        final long fetched;
        final int code;
        final boolean isDay;

        Data(double temp, int code, boolean isDay, long fetched) {
            this(temp, code, isDay, fetched, Double.NaN, null, fetched);
        }

        Data(double temp, int code, boolean isDay, long fetched, double humidity,
                JSONObject daily, long now) {
            temperature = Conditions.temperature(temp);
            description = Conditions.label(code);
            this.code = code;
            this.fetched = fetched;
            this.isDay = isDay;
            this.humidity = percent(humidity);

            // Match actual local dates, even when an offline TV reuses yesterday's forecast.
            JSONArray dates = daily == null ? null : daily.optJSONArray("time");
            String todayRange = null, todayRain = null;
            ArrayList<Day> following = new ArrayList<>(3);
            for (int offset = 0; dates != null && offset <= 3; offset++) {
                VietnameseDates.Civil date = VietnameseDates.local(now + offset * 86400000L);
                String iso = String.format(Locale.US, "%04d-%02d-%02d", date.year, date.month, date.day);
                int i = 0;
                while (i < dates.length() && !iso.equals(dates.optString(i))) i++;
                if (i == dates.length()) continue;
                String degrees = temperatureRange(daily, i);
                if (offset == 0) {
                    todayRange = degrees;
                    todayRain = percent(value(daily, "precipitation_probability_max", i));
                } else {
                    double wmo = value(daily, "weather_code", i);
                    if (degrees == null || wmo != (int) wmo || wmo < 0 || wmo > 99) continue;
                    String label = date.weekday == Calendar.SUNDAY ? "CN" : "T" + date.weekday;
                    following.add(new Day(label, degrees, (int) wmo));
                }
            }
            range = todayRange;
            rain = todayRain;
            next = following.toArray(new Day[following.size()]);
        }

        private static double value(JSONObject daily, String key, int index) {
            JSONArray values = daily.optJSONArray(key);
            return values == null ? Double.NaN : values.optDouble(index, Double.NaN);
        }

        private static String percent(double value) {
            return value >= 0 && value <= 100 ? Math.round(value) + "%" : null;
        }

        private static String temperatureRange(JSONObject daily, int index) {
            double low = value(daily, "temperature_2m_min", index);
            double high = value(daily, "temperature_2m_max", index);
            if (low >= -100 && low <= high && high <= 100) {
                return Math.round(low) + "–" + Math.round(high) + "°";
            }
            return null;
        }

        boolean stale() { long age = System.currentTimeMillis() - fetched; return age < 0 || age >= MAX_AGE; }
    }
    interface Callback { void done(boolean ok); }
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("current", 0); }
    static Data cached(Context c) {
        return fromCache(prefs(c).getAll(), System.currentTimeMillis());
    }

    static Data fromCache(Map<String, ?> snapshot, long now) {
        // One snapshot keeps current readings and daily values from the same refresh.
        if (!(snapshot.get("temperature") instanceof Integer)) return null;
        float temp = Float.intBitsToFloat((int) snapshot.get("temperature"));
        int code = snapshot.get("code") instanceof Integer ? (int) snapshot.get("code") : -1;
        boolean isDay = !Boolean.FALSE.equals(snapshot.get("day"));
        long fetched = snapshot.get("fetched") instanceof Long ? (long) snapshot.get("fetched") : 0;
        Object humidity = snapshot.get("humidity");
        Object daily = snapshot.get("daily");
        JSONObject days = null;
        if (daily instanceof String) {
            try { days = new JSONObject((String) daily); }
            catch (JSONException ignored) { /* Current weather still works on its own. */ }
        }
        try {
            return new Data(temp, code, isDay, fetched,
                    humidity instanceof Float ? (float) humidity : Double.NaN, days, now);
        } catch (IllegalArgumentException e) { return null; }
    }
    static File image(Context c) { return new File(c.getFilesDir(), "background.jpg"); }

    static synchronized void refresh(Context context, boolean force, Callback callback) {
        if (!Config.weather(context)) {
            if (callback != null) callback.done(false);
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (busy || (!force && lastAttempt >= 0 && now - lastAttempt < 15 * 60 * 1000L)) {
            if (callback != null) callback.done(false);
            return;
        }
        busy = true;
        lastAttempt = now;
        Context app = context.getApplicationContext();
        WORKER.execute(() -> {
            boolean success = false;
            try {
                if (!Config.weather(app)) return;
                JSONObject response = fetch();
                JSONObject json = response.getJSONObject("current");
                JSONObject daily = response.optJSONObject("daily");
                float humidity = (float) json.optDouble("relative_humidity_2m", Double.NaN);
                double t = json.getDouble("temperature_2m");
                int code = json.getInt("weather_code");
                boolean day = json.getInt("is_day") == 1;
                long time = System.currentTimeMillis();
                Data d = new Data(t, code, day, time, humidity, daily, time);
                if (!Config.weather(app)) return;
                if (!prefs(app).edit().putInt("temperature", Float.floatToIntBits((float)t))
                        .putInt("code", code).putBoolean("day", day).putLong("fetched", time)
                        .putFloat("humidity", humidity)
                        .putString("daily", daily == null ? null : daily.toString()).commit())
                    throw new IOException("Không lưu được dữ liệu");
                render(app, d);
                publish(app);
                success = true;
            } catch (Exception ex) {
                Log.w("ThoiTietVinhYen", "Không cập nhật được thời tiết", ex);
            } finally {
                synchronized (Weather.class) { busy = false; }
                boolean ok = success;
                if (callback != null) new Handler(Looper.getMainLooper()).post(() -> callback.done(ok));
            }
        });
    }
    static synchronized void render(Context c, Data data) throws IOException {
        Bitmap bitmap = Card.draw(c, data);
        AtomicFile out = new AtomicFile(image(c));
        FileOutputStream stream = null;
        try {
            stream = out.startWrite();
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 98, stream)) throw new IOException("JPEG");
            out.finishWrite(stream);
        } catch (IOException | RuntimeException e) {
            if (stream != null) out.failWrite(stream);
            throw e;
        } finally { bitmap.recycle(); }
    }
    private static JSONObject fetch() throws Exception {
        HttpsURLConnection connection = (HttpsURLConnection)new URL(URL_TEXT).openConnection();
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
    static void publish(Context c) {
        c.sendBroadcast(new Intent("tv.projectivy.plugin.action.WALLPAPER_PROVIDER_UPDATED")
                .setPackage(LAUNCHER)
                .putExtra("tv.projectivy.plugin.extra.PROVIDER_ID", UUID)
                .putExtra("tv.projectivy.plugin.extra.UPDATE_REASON", 2));
    }
}
