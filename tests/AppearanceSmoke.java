package com.tvstyle.app;

import java.util.HashMap;
import static com.tvstyle.app.Appearance.Item.*;

class AppearanceSmoke {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        HashMap<String, Integer> saved = new HashMap<>();
        String[] photos = {"5y6m35", "vp3dep", "3qg623"};
        java.util.Set<String> titles = new java.util.HashSet<>();
        for (int i = -1; i <= 13; i++) {
            saved.put("theme", i);
            int code = new Appearance(saved).get(THEME);
            boolean personal = i >= 4 && i <= 6;
            boolean retained = i >= 10 && i <= 12;
            check(code == (personal || retained ? i : 10), "migrate saved wallpaper " + i);
            check(Appearance.personal(code) == personal, "personal slot " + i);
            if (personal) check(Appearance.wallpaperId(code) == null, "personal background " + i);
            else {
                check(photos[code-10].equals(Appearance.wallpaperId(code)), "wrong 4K asset " + i);
                if (retained) check(titles.add(Appearance.themeName(code)), "unique 4K titles");
            }
        }
        saved.clear();
        check(new Appearance(saved).get(THEME) == 10, "default 4K photo");
        check(Appearance.LAYOUTS.length == 28 && Appearance.LAYOUT_HINTS.length == 28, "28 choices");
        for (int layout = 0; layout < 28; layout++) {
            saved.put("layout", layout);
            Appearance loaded = new Appearance(saved);
            check(loaded.get(LAYOUT) == layout && loaded.copy().get(LAYOUT) == layout, "persist layout");
            int n = loaded.widget();
            boolean legacy = layout == 3 || layout == 7;
            boolean stats = legacy || java.util.Arrays.asList(2,3,8,11,12,14,15,16).contains(n);
            boolean hourly = java.util.Arrays.asList(3,5,7,8,9,10,11,12,16,20).contains(n);
            boolean forecast = legacy || hourly || n == 17 || n == 18 || n == 19;
            check(loaded.detail() == (stats || forecast), "forecast menu " + layout);
            check(loaded.supportsDetail(HUMIDITY) == stats, "humidity " + layout);
            check(loaded.supportsDetail(RANGE) == stats, "range " + layout);
            check(loaded.supportsDetail(RAIN) == (stats || n == 18 || n == 20), "rain " + layout);
            check(loaded.supportsDetail(FORECAST) == forecast, "forecast control " + layout);
            check(loaded.hasHourly() == hourly, "hourly schedule " + layout);
            loaded.set(FORECAST, 0);
            check(!loaded.hasHourly(), "no scheduled updates for hidden hourly data");
            check(loaded.supportsDetail(FORECAST) == forecast, "can restore hidden forecast");
            loaded.set(FORECAST, 100);
            check(loaded.widget() == Math.max(0,layout-7), "catalogue ID");
            check(loaded.hasClock() == (layout==8 || layout>=12 && layout<=15), "clock schedule");
            loaded.set(CONTENT, 1);
            check(!loaded.hasHourly(), "offline calendar never uses hourly data");
            check(!loaded.weather() && !loaded.detail(), "calendar only");
        }
        saved.clear();
        int[] anchors = {0, 2, 6, 8};
        int[] scales = {82, 100, 118};
        for (int corner = 0; corner < anchors.length; corner++) {
            for (int size = 0; size < scales.length; size++) {
                saved.put("position", corner);
                saved.put("size", size);
                saved.put("theme", 4);
                Appearance style = new Appearance(saved);
                check(style.anchorIndex() == anchors[corner], "v1.4 corner");
                check(style.get(SCALE) == scales[size], "v1.4 size");
                check(style.get(THEME) == Appearance.LOCAL, "v1.4 gallery");
            }
        }
        saved.put("content", 1);
        saved.put("scale", 90);
        saved.put("x", 888);
        saved.put("y", 35);
        Appearance style = new Appearance(saved);
        check(style.calendar() && !style.weather(), "offline calendar");
        check(style.get(SCALE) == 90 && style.anchorIndex() == -1, "saved custom settings");
        check(style.get(X) == 888 && style.get(Y) == 35, "custom position");
        check(style.get(SHARPNESS) == 50 && SHARPNESS.step == 10 && !SHARPNESS.component, "default clarity");
        Appearance trial = style.copy();
        trial.set(SHARPNESS, -50);
        check(trial.get(SHARPNESS) == 0 && trial.get(ALPHA) == style.get(ALPHA), "edge off, opacity unchanged");
        trial.set(SHARPNESS, 120);
        check(trial.get(SHARPNESS) == 100 && style.get(SHARPNESS) == 50, "trial isolated, upper limit");
        saved.put("sharpness", 70);
        check(new Appearance(saved).get(SHARPNESS) == 70, "stored clarity");
        check(Appearance.ICONS.length == 11 && style.get(ICON_SET) == 0, "v2.1 keeps classic artwork");
        check(!ICON_SET.component, "style must not toggle visibility");
        trial = style.copy();
        trial.set(SYMBOL, 0);
        for (int id=0; id<Appearance.ICONS.length; id++) {
            trial.set(ICON_SET, id);
            check(!trial.on(SYMBOL) && trial.get(ICON_SET)==id, "hidden icon stays hidden");
            check(trial.get(SHARPNESS)==style.get(SHARPNESS), "sharpness remains independent");
            saved.put("iconSet", id);
            check(new Appearance(saved).get(ICON_SET)==id, "stored icon set");
        }
        trial.set(ICON_SET, -1);
        check(trial.get(ICON_SET)==0, "lower icon limit");
        trial.set(ICON_SET, 100);
        check(trial.get(ICON_SET)==10 && style.get(ICON_SET)==0, "isolated preview and upper icon limit");
        for (int i = 0; i < 9; i++) {
            style.anchor(i);
            check(style.anchorIndex() == i, "anchor round trip");
        }
        style.set(X, -10);
        style.set(Y, 2200);
        check(style.anchorIndex() == 6, "motion limits");
        style.set(LAYOUT, Appearance.MINIMAL);
        check(!style.on(style.opacity()), "transparent preset");
        style.set(LAYOUT, Appearance.DETAIL);
        check(!style.detail(), "no forecast in calendar mode");
        style.set(CONTENT, 2);
        check(style.detail() && !style.calendar(), "weather detail only");
        System.out.println("PASS: v1.4 migration, 9 positions, movement limits and display modes");
    }
}
