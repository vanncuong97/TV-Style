package com.tvstyle.app;

/**
 * Vietnamese administrative units for the location picker. No coordinates are
 * stored here. The last two columns pair forecast points in CityList with
 * their pre-merger units at the same position, separated by vertical bars.
 * Each first point is a suggested locality, not a province-wide forecast.
 *
 * Sources: 202/2025/QH15, 19/2025/QD-TTg and the Government's current list
 * of provinces and central cities at https://chinhphu.vn/thong-tin-tinh-thanh.
 */
final class ProvinceData {
    private ProvinceData() {}

    // Code, name, type, former units, forecast points, former unit per point.
    static final String[][] ROWS = {
        {"91", "An Giang", "Tỉnh", "An Giang|Kiên Giang",
            "Rạch Giá|Long Xuyên|Châu Đốc|Hà Tiên|Phú Quốc", "Kiên Giang|An Giang|An Giang|Kiên Giang|Kiên Giang"},
        {"24", "Bắc Ninh", "TP.", "Bắc Ninh|Bắc Giang",
            "Bắc Giang|Bắc Ninh|Từ Sơn", "Bắc Giang|Bắc Ninh|Bắc Ninh"},
        {"96", "Cà Mau", "Tỉnh", "Cà Mau|Bạc Liêu",
            "Cà Mau|Bạc Liêu", "Cà Mau|Bạc Liêu"},
        {"04", "Cao Bằng", "Tỉnh", "Cao Bằng",
            "Cao Bằng", "Cao Bằng"},
        {"92", "Cần Thơ", "TP.", "Cần Thơ|Sóc Trăng|Hậu Giang",
            "Cần Thơ|Sóc Trăng|Vị Thanh", "Cần Thơ|Sóc Trăng|Hậu Giang"},
        {"48", "Đà Nẵng", "TP.", "Đà Nẵng|Quảng Nam",
            "Đà Nẵng|Tam Kỳ|Hội An", "Đà Nẵng|Quảng Nam|Quảng Nam"},
        {"66", "Đắk Lắk", "Tỉnh", "Đắk Lắk|Phú Yên",
            "Buôn Ma Thuột|Tuy Hòa|Buôn Hồ", "Đắk Lắk|Phú Yên|Đắk Lắk"},
        {"11", "Điện Biên", "Tỉnh", "Điện Biên",
            "Điện Biên Phủ", "Điện Biên"},
        {"75", "Đồng Nai", "TP.", "Đồng Nai|Bình Phước",
            "Biên Hòa|Đồng Xoài|Long Khánh", "Đồng Nai|Bình Phước|Đồng Nai"},
        {"82", "Đồng Tháp", "Tỉnh", "Đồng Tháp|Tiền Giang",
            "Mỹ Tho|Cao Lãnh|Hồng Ngự|Sa Đéc", "Tiền Giang|Đồng Tháp|Đồng Tháp|Đồng Tháp"},
        {"52", "Gia Lai", "Tỉnh", "Gia Lai|Bình Định",
            "Quy Nhơn|Pleiku", "Bình Định|Gia Lai"},
        {"01", "Hà Nội", "TP.", "Hà Nội",
            "Hà Nội|Hà Đông|Sơn Tây", "Hà Nội|Hà Nội|Hà Nội"},
        {"42", "Hà Tĩnh", "Tỉnh", "Hà Tĩnh",
            "Hà Tĩnh", "Hà Tĩnh"},
        {"31", "Hải Phòng", "TP.", "Hải Phòng|Hải Dương",
            "Hải Phòng|Hải Dương|Cát Bà|Chí Linh", "Hải Phòng|Hải Dương|Hải Phòng|Hải Dương"},
        {"79", "Hồ Chí Minh", "TP.", "Hồ Chí Minh|Bình Dương|Bà Rịa - Vũng Tàu",
            "Hồ Chí Minh|Thủ Dầu Một|Bà Rịa|Côn Đảo|Dĩ An|Thủ Đức|Thuận An|Vũng Tàu", "Hồ Chí Minh|Bình Dương|Bà Rịa - Vũng Tàu|Bà Rịa - Vũng Tàu|Bình Dương|Hồ Chí Minh|Bình Dương|Bà Rịa - Vũng Tàu"},
        {"46", "Huế", "TP.", "Huế",
            "Huế", "Huế"},
        {"33", "Hưng Yên", "Tỉnh", "Hưng Yên|Thái Bình",
            "Hưng Yên|Thái Bình", "Hưng Yên|Thái Bình"},
        {"56", "Khánh Hòa", "Tỉnh", "Khánh Hòa|Ninh Thuận",
            "Nha Trang|Phan Rang - Tháp Chàm|Cam Ranh|Ninh Hòa", "Khánh Hòa|Ninh Thuận|Khánh Hòa|Khánh Hòa"},
        {"12", "Lai Châu", "Tỉnh", "Lai Châu",
            "Lai Châu", "Lai Châu"},
        {"20", "Lạng Sơn", "Tỉnh", "Lạng Sơn",
            "Lạng Sơn", "Lạng Sơn"},
        {"15", "Lào Cai", "Tỉnh", "Lào Cai|Yên Bái",
            "Yên Bái|Lào Cai|Mù Cang Chải|Sa Pa", "Yên Bái|Lào Cai|Yên Bái|Lào Cai"},
        {"68", "Lâm Đồng", "Tỉnh", "Lâm Đồng|Bình Thuận|Đắk Nông",
            "Đà Lạt|Phan Thiết|Gia Nghĩa|Bảo Lộc|La Gi|Mũi Né", "Lâm Đồng|Bình Thuận|Đắk Nông|Lâm Đồng|Bình Thuận|Bình Thuận"},
        {"40", "Nghệ An", "Tỉnh", "Nghệ An",
            "Vinh|Cửa Lò", "Nghệ An|Nghệ An"},
        {"37", "Ninh Bình", "Tỉnh", "Ninh Bình|Hà Nam|Nam Định",
            "Ninh Bình|Phủ Lý|Nam Định", "Ninh Bình|Hà Nam|Nam Định"},
        {"25", "Phú Thọ", "Tỉnh", "Phú Thọ|Vĩnh Phúc|Hòa Bình",
            "Việt Trì|Vĩnh Yên|Hòa Bình|Phúc Yên|Tam Đảo", "Phú Thọ|Vĩnh Phúc|Hòa Bình|Vĩnh Phúc|Vĩnh Phúc"},
        {"51", "Quảng Ngãi", "Tỉnh", "Quảng Ngãi|Kon Tum",
            "Quảng Ngãi|Kon Tum|Lý Sơn", "Quảng Ngãi|Kon Tum|Quảng Ngãi"},
        {"22", "Quảng Ninh", "TP.", "Quảng Ninh",
            "Hạ Long|Cẩm Phả|Móng Cái|Uông Bí", "Quảng Ninh|Quảng Ninh|Quảng Ninh|Quảng Ninh"},
        {"44", "Quảng Trị", "Tỉnh", "Quảng Trị|Quảng Bình",
            "Đồng Hới|Đông Hà", "Quảng Bình|Quảng Trị"},
        {"14", "Sơn La", "Tỉnh", "Sơn La",
            "Sơn La|Mộc Châu", "Sơn La|Sơn La"},
        {"80", "Tây Ninh", "Tỉnh", "Tây Ninh|Long An",
            "Tân An|Tây Ninh", "Long An|Tây Ninh"},
        {"19", "Thái Nguyên", "Tỉnh", "Thái Nguyên|Bắc Kạn",
            "Thái Nguyên|Bắc Kạn|Phổ Yên|Sông Công", "Thái Nguyên|Bắc Kạn|Thái Nguyên|Thái Nguyên"},
        {"38", "Thanh Hóa", "Tỉnh", "Thanh Hóa",
            "Thanh Hóa|Sầm Sơn", "Thanh Hóa|Thanh Hóa"},
        {"08", "Tuyên Quang", "Tỉnh", "Tuyên Quang|Hà Giang",
            "Tuyên Quang|Hà Giang|Đồng Văn", "Tuyên Quang|Hà Giang|Hà Giang"},
        {"86", "Vĩnh Long", "Tỉnh", "Vĩnh Long|Bến Tre|Trà Vinh",
            "Vĩnh Long|Bến Tre|Trà Vinh", "Vĩnh Long|Bến Tre|Trà Vinh"},
    };
}
