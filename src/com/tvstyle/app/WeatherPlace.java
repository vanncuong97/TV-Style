package com.tvstyle.app;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Map;

/** Only an explicitly confirmed forecast location is persisted. */
final class WeatherPlace {
    final String name;
    final double lat, lon;

    WeatherPlace(String label, double latitude, double longitude) {
        String cleaned = label == null ? "" : label.trim();
        if (!valid(latitude, longitude) || cleaned.isEmpty() || cleaned.length() > 80
                || cleaned.matches("(?s).*[\\p{Cc}\\p{Cf}].*"))
            throw new IllegalArgumentException("Invalid place");
        name = cleaned;
        lat = Math.round(latitude * 10000.0) / 10000.0;
        lon = Math.round(longitude * 10000.0) / 10000.0;
    }

    static boolean valid(double lat, double lon) {
        return lat >= 8 && lat <= 24 && lon >= 102 && lon <= 117;
    }

    static String key(double lat,double lon) {
        return Math.round(lat*10000.0)/10000.0 + "," + Math.round(lon*10000.0)/10000.0;
    }
    String key() { return lat + "," + lon; }
    private String display;
    String fullName() {
        if (display==null) display=VietnamPlaces.display(this);
        return display;
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("weather_place", Context.MODE_PRIVATE);
    }

    static WeatherPlace read(Context c) {
        Map<String, ?> saved = prefs(c).getAll();
        Object name = saved.get("name"), lat = saved.get("lat"), lon = saved.get("lon");
        if (!(name instanceof String && lat instanceof String && lon instanceof String)) return null;
        try {
            return new WeatherPlace((String)name, Double.parseDouble((String)lat), Double.parseDouble((String)lon));
        } catch (IllegalArgumentException invalid) { return null; }
    }

    static long stamp(Context c) {
        Object revision = prefs(c).getAll().get("revision");
        return revision instanceof Long ? (Long)revision : 0L;
    }

    static void save(Context c, WeatherPlace value) {
        synchronized (Weather.class) {
            prefs(c).edit().putString("name", value.name)
                    .putString("lat", Double.toString(value.lat))
                    .putString("lon", Double.toString(value.lon))
                    .putLong("revision", stamp(c) + 1L).apply();
        }
    }
}

