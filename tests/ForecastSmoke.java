package com.tvstyle.app;

import java.util.Calendar;
import java.util.HashMap;
import java.util.TimeZone;
import org.json.JSONObject;

// Run with an Android-compatible org.json implementation before android.jar on the JVM classpath.
final class ForecastSmoke {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        Calendar local = Calendar.getInstance(TimeZone.getTimeZone("GMT+07:00"));
        local.clear();
        local.set(2026, Calendar.DECEMBER, 12, 23, 59, 59);
        long fetched = local.getTimeInMillis();
        JSONObject days = new JSONObject("{"
                + "'time':['2026-12-12','2026-12-13','2026-12-14','2026-12-15'],"
                + "'temperature_2m_min':[17.7,21.1,19.7,19.4],"
                + "'temperature_2m_max':[23.5,26.9,22.9,22.3],"
                + "'precipitation_probability_max':[85,0,33,51],"
                + "'weather_code':[53,51,53,53]}");
        Weather.Data today = new Weather.Data(23.2, 1, false, fetched, 76, days, fetched);
        check("76%".equals(today.humidity) && "85%".equals(today.rain), "current percentages");
        check("18–24°".equals(today.range) && today.next.length == 3, "daily range and count");
        check("CN".equals(today.next[0].label) && today.next[0].code == 51, "Sunday and code");
        check("T2".equals(today.next[1].label) && "19–22°".equals(today.next[2].range), "next days");

        HashMap<String, Object> cache = new HashMap<>();
        cache.put("temperature", Float.floatToIntBits(23.2f));
        cache.put("code", 1);
        cache.put("day", false);
        cache.put("fetched", fetched);
        check(Weather.fromCache(cache, "selected", fetched) == null, "unmarked cache");
        cache.put("place", "selected");
        check(Weather.fromCache(cache, null, fetched) == null, "no confirmed place");
        check(Weather.fromCache(cache, "other", fetched) == null, "another location");
        Weather.Data legacy = Weather.fromCache(cache, "selected", fetched);
        check("23°C".equals(legacy.temperature) && !legacy.isDay && legacy.humidity == null
                && legacy.range == null && legacy.rain == null && legacy.next.length == 0, "matching current-only data");
        cache.put("humidity", 76f);
        cache.put("daily", days.toString());
        Weather.Data overnight = Weather.fromCache(cache, "selected", fetched + 1000);
        check("21–27°".equals(overnight.range) && "0%".equals(overnight.rain), "midnight in Vietnam");
        check(overnight.next.length == 2 && "T2".equals(overnight.next[0].label), "no past days");
        Weather.Data expired = new Weather.Data(23.2, 1, false, fetched, 76, days, fetched + 7 * 86400000L);
        check(expired.range == null && expired.rain == null && expired.next.length == 0, "expired dates");

        days.getJSONArray("temperature_2m_min").put(1, JSONObject.NULL);
        days.getJSONArray("weather_code").put(2, JSONObject.NULL);
        days.getJSONArray("precipitation_probability_max").put(0, 110);
        Weather.Data partial = new Weather.Data(23.2, 1, false, fetched, -1, days, fetched);
        check(partial.humidity == null && partial.rain == null, "invalid percentages");
        check(partial.next.length == 1 && "T3".equals(partial.next[0].label), "incomplete days");
        cache.put("daily", "broken");
        Weather.Data invalid = Weather.fromCache(cache, "selected", fetched);
        check("76%".equals(invalid.humidity) && invalid.range == null, "corrupt daily cache");
        cache.put("temperature", Float.floatToIntBits(Float.NaN));
        check(Weather.fromCache(cache, "selected", fetched) == null, "invalid cached temperature");
        System.out.println("PASS: forecast, Vietnam midnight rollover, partial, expired and location-specific data");
    }
}
