package vn.mivinhphuc.weather.studio;

import java.util.HashMap;
import static vn.mivinhphuc.weather.studio.Appearance.Item.*;

class AppearanceSmoke {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
    public static void main(String[] args) {
        HashMap<String, Integer> saved = new HashMap<>();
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
