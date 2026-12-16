package com.tvstyle.app;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.TimeZone;
import org.json.JSONArray;
import org.json.JSONObject;

// Run alongside ForecastSmoke on a JVM with an Android-compatible org.json library.
final class ExtendedForecastSmoke {
    private static void check(boolean ok, String why) {
        if (!ok) throw new AssertionError(why);
    }

    public static void main(String[] args) throws Exception {
        Calendar local = Calendar.getInstance(TimeZone.getTimeZone("GMT+07:00"), Locale.US);
        local.clear();
        local.set(2026, Calendar.DECEMBER, 31, 23, 59, 59);
        long now = local.getTimeInMillis();
        JSONObject daily = new JSONObject("{"
                + "'time':['2026-12-31','2027-01-01','2027-01-02','2027-01-03','2027-01-04','2027-01-05'],"
                + "'temperature_2m_min':[12,-2.3,18,16,14,13],"
                + "'temperature_2m_max':[23,10.8,25,22,21,20],"
                + "'precipitation_probability_max':[88,0,50,100,4,null],"
                + "'weather_code':[53,51,53,53,2,0]}");
        JSONArray times = new JSONArray(), temps = new JSONArray(), codes = new JSONArray(),
                chances = new JSONArray(), light = new JSONArray();
        // Include the same clock hour on previous and next dates, beyond the 24-hour window.
        for (int i = -24; i <= 24; i++) {
            int h = (i + 24) % 24;
            String date = i < 0 ? "2026-12-31" : i == 24 ? "2027-01-02" : "2027-01-01";
            times.put(String.format(Locale.US, "%sT%02d:00", date, h));
            temps.put(9.8 + i);
            codes.put(i < 0 ? 95 : 2);
            chances.put(i * 4);
            light.put(h >= 6 && h < 18 ? 1 : 0);
        }
        JSONObject hours = new JSONObject().put("time", times).put("temperature_2m", temps)
                .put("is_day", light).put("weather_code", codes).put("precipitation_probability", chances);
        HashMap<String, Object> cache = new HashMap<>();
        cache.put("place", "test");
        cache.put("fetched", now);
        cache.put("temperature", Float.floatToIntBits(12f));
        cache.put("daily", daily.toString());
        Weather.Data legacy = Weather.fromCache(cache, "test", now);
        check(legacy.hours.length == 0 && legacy.wind == null && legacy.direction == -1, "legacy cache");
        cache.put("hourly", hours.toString());
        cache.put("wind", 11.8f);
        cache.put("direction", 359.8f);
        Weather.Data full = Weather.fromCache(cache, "test", now);
        check(full.days.length == 5 && full.next.length == 3, "five-day and legacy windows");
        check("T6".equals(full.days[0].label) && full.days[0].low == -2 && full.days[0].high == 11
                && full.days[0].rain == 0 && full.days[4].rain == -1, "day metrics");
        check("12 km/h".equals(full.wind) && full.direction == 0, "wind, north wraps to 0");
        check(full.hours.length == 24 && full.hours[0].hour == 0 && full.hours[23].hour == 23,
                "next 24 full hours");
        check(full.hours[0].temp == 10 && full.hours[0].code == 2 && full.hours[0].rain == 0
                && !full.hours[0].isDay && full.hours[6].isDay, "correct day and night values");
        Weather.Data midnight = Weather.fromCache(cache, "test", now + 1000);
        check(midnight.hours.length == 24 && midnight.hours[0].hour == 1
                && midnight.hours[23].temp == 34 && midnight.days.length == 4, "new year at UTC+7");
        Weather.Data old = Weather.fromCache(cache, "test", now + 7 * 86400000L);
        check(old.hours.length == 0 && old.days.length == 0, "do not recycle stale dates");
        temps.put(24, JSONObject.NULL);
        codes.put(25, 2.5);
        chances.put(26, 101);
        light.put(27, 2);
        daily.getJSONArray("temperature_2m_min").put(1, 99);
        Weather.Data partial = new Weather.Data(18, 1, true, now, 50, daily, now, hours, -1, 361);
        check(partial.hours.length == 21 && partial.hours[0].hour == 2
                && partial.hours[0].rain == -1 && partial.hours[1].hour == 4, "invalid hourly values");
        check(partial.days.length == 4 && partial.next.length == 2 && partial.wind == null
                && partial.direction == -1, "bad direction and incomplete first three days");
        cache.put("hourly", "broken");
        Weather.Data fallback = Weather.fromCache(cache, "test", now);
        check(fallback.hours.length == 0 && fallback.days.length == 5, "isolated hourly parse fault");
        System.out.println("PASS: 24-hour and five-day forecasts, wind, partial data, cache, UTC+7 year rollover");
    }
}
