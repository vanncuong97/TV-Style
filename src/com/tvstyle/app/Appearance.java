package com.tvstyle.app;

import java.util.Map;

/** Settings shared by the on-device editor and the exported wallpaper. */
final class Appearance {
    static final int LOCAL = 4, WEB = 5, PHONE = 6;
    static final int HORIZONTAL = 0, VERTICAL = 1, MINIMAL = 2, DETAIL = 3;
    static final int STRIP = 4, BIG_DATE = 5, CENTERED = 6, OUTLOOK = 7;
    // Preserve the original IDs of personal (4..6) and public landscape (10..12) choices.
    static final int FIRST_PHOTO = 10;
    static final class Landscape {
        final String id, title;
        Landscape(String id, String title) { this.id = id; this.title = title; }
    }
    static final Landscape[] LANDSCAPES = {
        new Landscape("5y6m35", "Núi Cook"),
        new Landscape("vp3dep", "Thung lũng Funes"),
        new Landscape("3qg623", "Đồng quê Thụy Điển")
    };
    static String wallpaperId(int theme) {
        int index = theme - FIRST_PHOTO;
        return index >= 0 && index < LANDSCAPES.length ? LANDSCAPES[index].id : null;
    }
    static String themeName(int theme) {
        if (wallpaperId(theme) != null) return LANDSCAPES[theme - FIRST_PHOTO].title;
        return "Ảnh của bạn";
    }
    static boolean personal(int theme) { return theme == LOCAL || theme == WEB || theme == PHONE; }
    static final int FIRST_WIDGET = 8;
    static final String[] LAYOUTS = {"Ngang", "Dọc", "Tối giản", "Đầy đủ",
            "Thanh gọn", "Lịch lớn", "Căn giữa", "Dự báo dọc",
            "01 · Đồng hồ và hai lịch", "02 · Nhiệt độ lớn",
            "03 · Kính mờ", "04 · Lịch hai cột",
            "05 · Đồng hồ chia ô", "06 · Đồng hồ lật",
            "07 · Dải nhiệt ba ngày", "08 · Bảng dọc",
            "09 · Bảy giờ nền sáng", "10 · Dải ngày và đêm",
            "11 · Tám mốc giờ", "12 · Viền vàng",
            "13 · Đồi và mây", "14 · Khung trời mưa",
            "15 · La bàn gió", "16 · Trời chuyển sắc",
            "17 · Năm ngày nền sáng", "18 · Bốn ngày và mưa",
            "19 · Hai đường nhiệt", "20 · Nhiệt độ và mưa"};
    static final String[] LAYOUT_HINTS = {"Thời tiết và lịch cạnh nhau", "Lịch dưới thời tiết",
            "Nền trong suốt mặc định", "Dự báo ba ngày theo hàng ngang",
            "Thông tin gói trong một dải mỏng", "Làm nổi bật ngày trong tháng",
            "Xếp đối xứng theo trục giữa", "Ba ngày tới theo từng dòng",
            "Giờ lớn, ngày dương và lịch âm", "Nhiệt độ nổi trên ảnh nền",
            "Sáu mốc giờ sau lớp kính mờ", "Lịch bên trái, thời tiết bên phải",
            "Hai ô giờ và nhiệt độ, hai mốc kế tiếp", "Hai ô số lớn, thời tiết ở chân đồng hồ",
            "Theo giờ và khoảng nhiệt ba ngày", "Đồng hồ, dự báo giờ và ngày",
            "Bảy mốc giờ dưới nhiệt độ hiện tại", "Dải màu cho 12 giờ tiếp theo",
            "Nhiệt độ và mưa theo giờ", "Nền đen, dự báo năm giờ",
            "Phong cảnh vẽ theo ngày và đêm", "Thông số dưới một dải phong cảnh",
            "Hướng và tốc độ gió", "Ánh sáng theo thời tiết hiện tại",
            "Năm ngày tới trên thẻ sáng", "Dự báo mưa trong bốn ngày",
            "Nhiệt độ cao và thấp theo ngày", "Nhiệt độ và khả năng mưa theo giờ"};
    static final String[] MODES = {"Thời tiết + lịch", "Chỉ lịch (ngoại tuyến)", "Chỉ thời tiết"};
    // Keep persisted IDs stable. Append new sets to the end.
    static final String[] ICONS = {"Mặc định", "Nét mảnh", "Nét màu", "Pha lê", "Hoàng hôn",
            "Ngọc bích", "Kẹo dẻo", "Giấy gấp", "Điểm ảnh", "Huy hiệu", "Truyện tranh"};
    static final String[] POSITIONS = {"Trên trái", "Trên giữa", "Trên phải", "Giữa trái",
            "Chính giữa", "Giữa phải", "Dưới trái", "Dưới giữa", "Dưới phải"};

    enum Item {
        THEME("theme", "Hình nền", FIRST_PHOTO, LOCAL, FIRST_PHOTO + LANDSCAPES.length - 1, 1),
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
        FORECAST("forecast", "Dự báo theo giờ và ngày"),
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
        if (item == Item.THEME && !personal(value) && wallpaperId(value) == null)
            value = FIRST_PHOTO;
        values[item.ordinal()] = Math.max(item.min, Math.min(item.max, value));
    }

    boolean weather() { return get(Item.CONTENT) != 1; }
    boolean calendar() { return get(Item.CONTENT) != 2; }
    private boolean withForecast() {
        return get(Item.LAYOUT) == DETAIL || get(Item.LAYOUT) == OUTLOOK;
    }
    int widget() { return Math.max(0, get(Item.LAYOUT) - FIRST_WIDGET + 1); }
    boolean hasClock() {
        int n = widget();
        return n == 1 || (n >= 5 && n <= 8);
    }
    private boolean hourlyLayout() {
        int n = widget();
        return n == 3 || n == 5 || (n >= 7 && n <= 12) || n == 16 || n == 20;
    }
    boolean hasHourly() { return weather() && on(Item.FORECAST) && hourlyLayout(); }
    // Layout capabilities are independent of visibility, so hidden fields can be restored.
    boolean supportsDetail(Item item) {
        if (!weather()) return false;
        int n = widget();
        if (item == Item.FORECAST)
            return withForecast() || hourlyLayout() || (n >= 17 && n <= 19);
        if (item == Item.RAIN && (n == 18 || n == 20)) return true;
        if (item != Item.RANGE && item != Item.HUMIDITY && item != Item.RAIN) return false;
        return withForecast() || n == 2 || n == 3 || n == 8 || n == 11 || n == 12
                || (n >= 14 && n <= 16);
    }
    boolean detail() { return supportsDetail(Item.FORECAST) || supportsDetail(Item.RANGE); }
    Item opacity() {
        if (get(Item.LAYOUT) == MINIMAL || widget() == 1 || widget() == 2 || widget() == 4) return Item.MIN_ALPHA;
        return withForecast() ? Item.FULL_ALPHA : Item.ALPHA;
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
