# TV Style 2.2-test

**Hình nền, thời tiết Vĩnh Yên và lịch âm Việt Nam cho Projectivy Launcher.** Bản thử dành cho Android TV và Google TV từ Android 6.0.

[**Tải TV Style 2.2-test cho TV**](https://raw.githubusercontent.com/vanncuong97/TV-Style/main/releases/v2.2-test/TV-Style-Projectivy-v2.2-test.apk) · [Tải mã nguồn ZIP](https://raw.githubusercontent.com/vanncuong97/TV-Style/main/releases/v2.2-test/TV-Style-v2.2-MaNguon.zip) · [Đối chiếu SHA-256](releases/v2.2-test/SHA256SUMS.txt) · [Xem 10 bộ biểu tượng mới](docs/TV-Style-v2.2-10-bo-bieu-tuong.png)

![Màn hình chọn kiểu biểu tượng trong TV Style](docs/TV-Style-v2.2-Chon-bieu-tuong.png)

## Cài trên TV

1. Mở tệp APK trên TV. Nếu đang dùng TV Style 1.8–2.1 hoặc Thời tiết Vĩnh Yên Plus 1.1–1.7 cùng chữ ký, chọn **Cập nhật** để giữ ảnh và thiết lập.
2. Mở **TV Style**, vào **Hình nền** để chọn ảnh có sẵn hoặc ảnh trên TV.
3. Trong **Projectivy Launcher**, vào **Cài đặt → Giao diện → Hình nền → Hình nền launcher → Plugins** và chọn **TV Style**.

## Chọn biểu tượng bằng remote

Vào **Nội dung thẻ → Kiểu biểu tượng**, dùng các phím mũi tên để xem trước, bấm **OK** để lưu hoặc **Back** để hủy. Bộ đã chọn dùng cho thời tiết hiện tại và dự báo 3 ngày. Chọn **Mặc định** để trở về kiểu ban đầu.

![Mười bộ biểu tượng thời tiết với các trạng thái ngày và đêm](docs/TV-Style-v2.2-10-bo-bieu-tuong.png)

- **Nội dung thẻ → Độ nét nội dung** điều chỉnh viền chữ và biểu tượng khi nền thẻ trong.
- **Kiểu thẻ → Bố cục → Đầy đủ** hiển thị dự báo 3 ngày khi có dữ liệu.
- **Nội dung thẻ → Nội dung → Chỉ lịch** hiển thị lịch âm và dương ngoại tuyến. Lịch âm tính theo giờ Việt Nam, hỗ trợ năm 2000–2050.

## Ảnh từ điện thoại

Chọn **Nhận ảnh từ điện thoại** rồi quét mã QR dùng một lần, có hiệu lực 5 phút. Điện thoại gửi tối đa 6 ảnh mỗi lượt qua máy chủ trung chuyển `anh.mivinhphuc.vn`. Ảnh được mã hóa trên điện thoại trước khi gửi. Chỉ chia sẻ mã QR với người được phép gửi ảnh.

Dùng remote duyệt từng ảnh. Ảnh được chấp nhận sẽ lưu vào thư mục công khai `Download/TV Style`. Để đặt làm nền, vào **Hình nền → Ảnh có trong TV**.

## Mã nguồn

Mã ứng dụng nằm trong [src](src), giao diện Projectivy trong [aidl](aidl) và bài kiểm thử trong [tests](tests). Xem [hướng dẫn biên dịch và kiểm thử](README-vi.md#build-và-kiểm-thử) để tạo APK bằng JDK 21 và Android SDK 35. Hãy dùng khóa ký riêng của bạn. Android yêu cầu cùng chữ ký khi cài đè lên bản đã phát hành.

## Thông tin bản thử

- Gói Android `vn.mivinhphuc.weather.studio` · mã phiên bản `13`.
- SHA-256 của APK `ddb413ec9bef24d544671add287861ad54285fd78142e6d50220248d7a6d17f2`.
- Bản cài đã được xác minh trên Xiaomi TV. Chức năng chọn biểu tượng được kiểm thử trên Android 15 mô phỏng. Ảnh minh họa dùng dữ liệu thời tiết mẫu.
- TV Style là tiện ích độc lập cho Projectivy Launcher. Dữ liệu thời tiết từ [Open-Meteo](https://open-meteo.com/), dùng cho mục đích cá nhân, phi thương mại. Ảnh Mộc Châu của [Linh Pham](https://unsplash.com/photos/photo-of-mountains-Ud8fi9jG44g).

[Ghi công và thư viện đi kèm](NOTICE.md) · [Giấy phép Apache 2.0 của giao diện Projectivy](LICENSE-Apache-2.0)
