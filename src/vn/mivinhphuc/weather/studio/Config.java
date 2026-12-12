package vn.mivinhphuc.weather.studio;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.File;

final class Config {
    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("appearance", 0);
    }
    static boolean weather(Context c) {
        return prefs(c).getInt("content", 0) != 1;
    }
    static Appearance read(Context c) { return new Appearance(prefs(c).getAll()); }
    static void save(Context c, Appearance style) {
        SharedPreferences.Editor edit = prefs(c).edit();
        for (Appearance.Item item : Appearance.Item.values()) edit.putInt(item.key, style.get(item));
        edit.putLong("stamp", stamp(c) + 1).apply();
        Weather.publish(c);
    }
    static long stamp(Context c) { return prefs(c).getLong("stamp", 0); }
    static File photo(Context c) { return new File(c.getFilesDir(), "user-wallpaper.jpg"); }
    static File webPhoto(Context c) { return new File(c.getFilesDir(), "web-wallpaper.jpg"); }
}
