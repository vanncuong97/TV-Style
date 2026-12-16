package com.tvstyle.app;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.File;
import java.util.Map;

final class Config {
    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("appearance", 0);
    }
    static boolean weather(Context c) {
        return prefs(c).getInt("content", 0) != 1;
    }
    static Appearance read(Context c) { return new Appearance(prefs(c).getAll()); }
    static void save(Context c, Appearance style) { save(c, style, false); }
    static void save(Context c, Appearance style, boolean replacedPhoto) {
        synchronized (Weather.class) {
            SharedPreferences saved = prefs(c);
            SharedPreferences.Editor edit = saved.edit();
            // Choosing a new local file can replace the image without changing the theme ID.
            boolean changed = replacedPhoto;
            Map<String, ?> values = saved.getAll();
            for (Appearance.Item item : Appearance.Item.values()) {
                int value = style.get(item);
                if (!Integer.valueOf(value).equals(values.get(item.key))) {
                    changed = true;
                    edit.putInt(item.key, value);
                }
            }
            if (changed) edit.putLong("stamp", stamp(c) + 1).apply();
        }
        WallpaperExport.request(c, WallpaperExport.PREFS_CHANGED);
    }
    static long stamp(Context c) { return prefs(c).getLong("stamp", 0); }
    static File photo(Context c) { return new File(c.getFilesDir(), "user-wallpaper.jpg"); }
    static File webPhoto(Context c) { return new File(c.getFilesDir(), "web-wallpaper.jpg"); }
}
