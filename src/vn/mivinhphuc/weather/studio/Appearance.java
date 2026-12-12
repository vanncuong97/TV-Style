package vn.mivinhphuc.weather.studio;

import java.util.Map;

/** Settings shared by the on-device editor and the exported wallpaper. */
final class Appearance {
    static final int LOCAL = 4, WEB = 5, PHONE = 6;
    static final int HORIZONTAL = 0, VERTICAL = 1, MINIMAL = 2, DETAIL = 3;
    static final String[] THEMES = {"Nền xanh tối", "Núi lúc bình minh", "Đồi xanh", "Trời đêm"};
    static final String[] LAYOUTS = {"Ngang", "Dọc", "Tối giản", "Đầy đủ"};
    static final String[] MODES = {"Thời tiết + lịch", "Chỉ lịch (ngoại tuyến)", "Chỉ thời tiết"};
    // Keep persisted IDs stable. Append new sets to the end.
    static final String[] ICONS = {"Mặc định", "Nét mảnh", "Nét màu", "Pha lê", "Hoàng hôn",
            "Ngọc bích", "Kẹo dẻo", "Giấy gấp", "Điểm ảnh", "Huy hiệu", "Truyện tranh"};
    static final String[] POSITIONS = {"Trên trái", "Trên giữa", "Trên phải", "Giữa trái",
            "Chính giữa", "Giữa phải", "Dưới trái", "Dưới giữa", "Dưới phải"};

    enum Item {
        THEME("theme", "Hình nền", 0, 0, PHONE, 1), // Values 4..6 remain valid for existing wallpapers.
        CONTENT("content", "Nội dung", 0, 0, MODES.length - 1, 1),
        LAYOUT("layout", "Bố cục", HORIZONTAL, 0, LAYOUTS.length - 1, 1),
        X("x", "Vị trí ngang", 0, 0, 1000, 1),
        Y("y", "Vị trí dọc", 0, 0, 1000, 1),
        SCALE("scale", "Cỡ thẻ", 100, 50, 150, 5),
        ALPHA("opacity", "Độ đậm nền thẻ", 70, 0, 100, 5),
        RADIUS("radius", "Bo góc", 22, 0, 52, 2),
        COLOR("color", "Màu chữ", 0xf6faff, 0, 0xffffff, 1),
        LOCATION("location", "Tên địa điểm"),
        TEMPERATURE("temperature", "Nhiệt độ"),
        SYMBOL("symbol", "Biểu tượng thời tiết"),
        DESCRIPTION("description", "Mô tả thời tiết"),
        WEEKDAY("weekday", "Thứ trong tuần"),
        SOLAR("solar", "Ngày dương"),
        LUNAR("lunar", "Ngày âm"),
        HUMIDITY("humidity", "Độ ẩm"),
        RANGE("range", "Nhiệt độ thấp và cao"),
        RAIN("rain", "Khả năng mưa"),
        FORECAST("forecast", "Dự báo 3 ngày"),
        FULL_ALPHA("detailOpacity", "Độ đậm nền thẻ", 75, 0, 100, 5),
        MIN_ALPHA("minimalOpacity", "Độ đậm nền thẻ", 0, 0, 100, 5),
        SHARPNESS("sharpness", "Độ nét nội dung", 50, 0, 100, 10),
        ICON_SET("iconSet", "Kiểu biểu tượng", 0, 0, ICONS.length - 1, 1);

        final String key, title;
        final boolean component;
        final int initial, min, max, step;

        Item(String key, String title) {
            // Zero hides a component. Other values are its relative type or icon size.
            this(key, title, 100, 0, 130, 5, true);
        }

        Item(String key, String title, int initial, int min, int max, int step) {
            this(key, title, initial, min, max, step, false);
        }

        private Item(String key, String title, int initial, int min, int max, int step, boolean component) {
            this.component = component;
            this.key = key;
            this.title = title;
            this.initial = initial;
            this.min = min;
            this.max = max;
            this.step = step;
        }
    }

    private final int[] values = new int[Item.values().length];

    Appearance(Map<String, ?> saved) {
        for (Item item : Item.values()) set(item, read(saved, item.key, item.initial));
        // Legacy corner and size choices are retained until the first edit.
        if (!saved.containsKey(Item.X.key)) {
            int corner = read(saved, "position", 0);
            if (corner >= 0 && corner < 4) anchor((corner / 2) * 6 + (corner % 2) * 2);
        }
        if (!saved.containsKey(Item.SCALE.key)) {
            int size = read(saved, "size", 1);
            if (size == 0 || size == 2) set(Item.SCALE, size == 0 ? 82 : 118);
        }
    }

    private static int read(Map<String, ?> saved, String key, int fallback) {
        Object value = saved.get(key);
        return value instanceof Integer ? (int)value : fallback;
    }

    Appearance copy() {
        Appearance copy = new Appearance(java.util.Collections.emptyMap());
        System.arraycopy(values, 0, copy.values, 0, values.length);
        return copy;
    }

    int get(Item item) { return values[item.ordinal()]; }
    boolean on(Item item) { return get(item) > 0; }
    void set(Item item, int value) {
        values[item.ordinal()] = Math.max(item.min, Math.min(item.max, value));
    }

    boolean weather() { return get(Item.CONTENT) != 1; }
    boolean calendar() { return get(Item.CONTENT) != 2; }
    boolean detail() { return weather() && get(Item.LAYOUT) == DETAIL; }
    Item opacity() {
        if (get(Item.LAYOUT) == MINIMAL) return Item.MIN_ALPHA;
        return get(Item.LAYOUT) == DETAIL ? Item.FULL_ALPHA : Item.ALPHA;
    }
    void anchor(int index) {
        set(Item.X, index % 3 * 500);
        set(Item.Y, index / 3 * 500);
    }
    int anchorIndex() {
        if (get(Item.X) % 500 != 0 || get(Item.Y) % 500 != 0) return -1;
        return get(Item.Y) / 500 * 3 + get(Item.X) / 500;
    }
    boolean weatherVisible() {
        return on(Item.TEMPERATURE) || on(Item.DESCRIPTION) || on(Item.SYMBOL);
    }
    boolean calendarVisible() {
        return on(Item.SOLAR) || on(Item.LUNAR) || on(Item.WEEKDAY);
    }
}
