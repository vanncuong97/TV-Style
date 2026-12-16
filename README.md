# TV Style 2.21-public

Hình nền 4K, thời tiết và lịch âm Việt Nam cho **Projectivy Launcher** trên Android TV và Google TV từ Android 6.0.

**Mã Downloader · `6420672`**

Trên TV, mở **Downloader**, nhập **6420672** và bấm **Go** để tải APK. [Liên kết ngắn](https://aftv.news/6420672) · [Kiểm tra đích tải](https://aftv.news/6420672+)

[**Tải APK cho TV**](https://raw.githubusercontent.com/vanncuong97/TV-Style/main/releases/TV-Style.apk) · [Mã nguồn ZIP](https://raw.githubusercontent.com/vanncuong97/TV-Style/main/releases/TV-Style-v2.21-public-MaNguon.zip) · [SHA-256](releases/SHA256SUMS.txt) · [Hướng dẫn đầy đủ](README-vi.md)

![Màn hình chính của TV Style với hai hàng Hình nền và Widget thời tiết](docs/TV-Style-2.21-home.png)

## Cài đặt

1. Mở **TV-Style.apk** sau khi tải xong và chọn **Cài đặt**. Bản 2.21-public dùng mã gói `com.tvstyle.app`, mã phiên bản 33. Khi cập nhật từ cùng mã gói và chữ ký, chọn **Cập nhật** để giữ thiết lập.
2. Mở **TV Style**. Chọn địa điểm dự báo hoặc dùng **Chỉ lịch** để xem lịch ngoại tuyến.
3. Trong **Projectivy Launcher**, mở **Cài đặt → Giao diện → Hình nền → Hình nền launcher → Plugins** rồi chọn **TV Style · 2.21**.

[Phiên bản 2.2-test](releases/v2.2-test/) dùng mã gói khác nên hai ứng dụng có thể cùng xuất hiện. Nếu đang dùng bản 2.2, hãy chọn nguồn **TV Style · 2.21** và thiết lập lại trong ứng dụng mới.

## Chọn nền và thẻ

- **Hình nền** có ba ảnh 4K ngoại tuyến, thư viện ảnh trên TV và mục nhận ảnh từ điện thoại. Khi cập nhật từ bản dùng thử sáu ảnh, ba ảnh còn lại và ảnh cá nhân giữ nguyên lựa chọn. Nếu nền cũ không còn trong bộ ảnh, ứng dụng chuyển sang Núi Cook.
- **Widget thời tiết** có 28 mẫu thẻ, tùy chỉnh vị trí, biểu tượng và kiểu chữ. Dùng các phím mũi tên để xem trước, **OK** để lưu và **Back** để hủy.
- Bản 2.21 bỏ tính năng giọng nói và quyền mic. Khi dự báo mới không làm thay đổi nội dung trên thẻ, ứng dụng giữ ảnh đang hiển thị.

![Màn hình xem trước Núi Cook, Thung lũng Funes và Đồng quê Thụy Điển](docs/TV-Style-2.21-wallpapers.png)

*Ảnh minh họa dùng dữ liệu mẫu trên Android mô phỏng.*

## Dữ liệu và quyền riêng tư

- Dự báo dùng [Open-Meteo](https://open-meteo.com/) cho mục đích cá nhân, phi thương mại. Xem [điều khoản](https://open-meteo.com/en/terms) trước khi triển khai tại cửa hàng. Chọn địa điểm trong danh sách có sẵn nếu không muốn dùng định vị hoặc tra cứu IP. Chế độ chỉ lịch không gọi dịch vụ dự báo.
- **Nhận ảnh từ điện thoại** dùng mã QR có hiệu lực 5 phút. Ảnh được mã hóa trên điện thoại trước khi gửi qua máy chủ `anh.mivinhphuc.vn`. Chỉ chia sẻ mã với người được phép gửi ảnh. Ảnh được duyệt trên TV sẽ nằm trong thư mục công khai `Download/TV Style`.

## Mã nguồn và kiểm thử

Xem [cách biên dịch và kiểm thử](README-vi.md#build-và-kiểm-thử) với JDK 21 và Android SDK 35. Dùng khóa ký của riêng bạn. Bản công khai đã qua kiểm tra chữ ký, gói cài đặt và kiểm thử trên Android 14 và 15 mô phỏng.

TV Style là tiện ích độc lập cho Projectivy Launcher. [Nguồn ảnh, dữ liệu và thư viện](NOTICE.md) · [Giấy phép Apache 2.0 của giao diện Projectivy](LICENSE-Apache-2.0)
