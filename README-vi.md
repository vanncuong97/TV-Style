# TV Style 2.21-public cho Projectivy

Màn hình chính gồm hai nhóm **Hình nền** và **Widget thời tiết**. Bản 2.21 bỏ phần giọng nói, tìm video và thử phím. Các lựa chọn thời tiết và hình nền được giữ khi cài đè bản cùng chữ ký.

## Cập nhật hình nền

TV Style vẫn lưu dữ liệu mới và thời điểm lấy dự báo. Khi nội dung trên thẻ không đổi, ứng dụng giữ nguyên ảnh và địa chỉ ảnh, không yêu cầu Projectivy tải lại vì lần lấy dự báo đó. Nếu phần hiển thị thay đổi, TV Style chuẩn bị xong ảnh mới trước khi thay ảnh cũ. Mẫu có đồng hồ vẫn cập nhật phút và ứng dụng vẫn báo khi bạn lưu thiết lập.

Trên Android 14 và 15 mô phỏng, mẫu 04 giữ cùng ảnh 4K sau hai lần nhận dự báo giống nhau, khi chỉ độ ẩm thay đổi hoặc khi 26,2°C vẫn hiển thị là 26°C. Khi đổi sang 27°C, ứng dụng gửi một thông báo. Việc chuyển giữa hai ảnh khác nhau do Projectivy thực hiện và cần kiểm tra riêng trên TV.

Dòng [open-meteo.com](https://open-meteo.com/) nằm gọn ở góc dưới bên phải thẻ. Riêng mẫu **04 · Lịch hai cột**, nguồn căn trái thẳng hàng với tên địa điểm và mô tả thời tiết. Trên mẫu **Thanh gọn**, nguồn nằm dưới phần thời tiết. Cảnh báo **Dữ liệu cũ** vẫn nổi bật khi dự báo quá hạn. Chế độ **Chỉ lịch** không hiển thị dòng nguồn thời tiết.

## Chọn thời tiết theo tỉnh, thành sau sáp nhập

Vào **Widget thời tiết → Vị trí → Địa điểm dự báo → Chọn tỉnh, thành**. Chọn **Phú Thọ → Vĩnh Yên → Dùng địa điểm này** để lấy dự báo cho Vĩnh Yên. Dùng **Back** để quay lại mà vẫn giữ nguyên địa điểm trước đó.

Danh sách ngoại tuyến có 100 điểm dự báo trong 34 tỉnh, thành. Các điểm là địa danh quen thuộc có tọa độ, không phải danh mục đầy đủ các xã, phường. Tên tỉnh cập nhật theo [Cục Thống kê](https://danhmuchanhchinh.nso.gov.vn/DiaBan1.aspx) và [danh mục sắp xếp cấp tỉnh](https://xaydungchinhsach.chinhphu.vn/chi-tiet-34-don-vi-hanh-chinh-cap-tinh-tu-12-6-2025-119250612141845533.htm). Khi nâng cấp, TV Style hiển thị tên tỉnh mới và tiếp tục dùng tọa độ đã lưu.

Trong **Tìm theo tên**, gõ tên mới hoặc cũ, có dấu hoặc không. Ví dụ, gõ `vinh phuc` sẽ lọc các điểm Vĩnh Yên, Phúc Yên và Tam Đảo. Tìm `phu tho` sẽ có thêm Việt Trì và Hòa Bình. Tên cũ của tỉnh vẫn có thể là tên riêng của một địa phương. Khi tra cứu trên mạng, hãy kiểm tra địa điểm và tỉnh trước khi xác nhận.

## Ảnh có trên TV

1. Mở **Hình nền → Ảnh có trên TV**. Ảnh nhận từ điện thoại gần đây nằm ở đầu danh sách. Với thư viện lớn, mỗi màn hình hiện tối đa chín ảnh.
2. Dùng phím mũi tên để chọn. Viền vàng đánh dấu ảnh đang xem. Bên trái là bản xem trước 16:9 theo đúng vị trí thẻ hiện tại. Tên tệp và kích thước ảnh gốc nằm bên dưới. Với ảnh dọc, ứng dụng lấy phần giữa để lấp đầy màn hình. Tệp gốc vẫn được giữ nguyên.
3. Nhấn **OK** để dùng ảnh làm nền hoặc **Back** để quay lại và giữ nền cũ. Chỉ di chuyển giữa các ảnh sẽ không làm đổi hình nền.
4. Từ ảnh cuối hàng, nhấn **→** để tới **Nhận ảnh từ điện thoại**. Nhấn **↑** để trở về ảnh vừa xem. Nếu TV chưa có ảnh, có thể mở mã QR ngay trong thư viện. Không cần cấp thêm quyền để xem ảnh mới nhận trên Android 10 trở lên.
5. Nếu chỉ có quyền xem một số ảnh, dùng **Đổi ảnh được phép**. Nếu chưa cấp quyền, chọn **Cho phép xem ảnh** để xem thêm ảnh trên TV. TV Style không yêu cầu quyền truy cập mọi tệp.

## Áp dụng thay đổi

Dùng phím mũi tên để xem trước. Nhấn **OK** để lưu hoặc **Back** để hủy thay đổi đang xem. Sau khi lưu, bạn có thể trở về màn hình chính ngay.

TV Style dựng ảnh ở chế độ nền, dùng lại ảnh đã hoàn tất khi Projectivy hỏi và bỏ các bản trung gian nếu bạn lưu liên tiếp. Trong lúc xử lý, ảnh trước vẫn có thể đọc được. Nếu ghi ảnh thất bại, ứng dụng giữ tệp cũ và có thể thử lại khi Projectivy yêu cầu.

Thông báo **Đã lưu** xác nhận lựa chọn trong TV Style. Khi ảnh sẵn sàng, TV Style gửi thông báo thay đổi thiết lập cho Projectivy (mã 1) hoặc thông báo ảnh thay đổi vì dữ liệu hay đồng hồ (mã 2). Projectivy quyết định thời điểm hiển thị. Thời hạn bộ nhớ đệm danh sách hình nền là một phút. Ứng dụng giới hạn việc tự động gọi dự báo theo chu kỳ 15 phút. Thao tác lưu không phải đợi hết chu kỳ này để gửi yêu cầu làm mới.

## Chọn ảnh nền 4K

Mở **Hình nền → Chọn hình nền có sẵn**. Di chuyển sang trái hoặc phải để xem thử, nhấn **OK** để lưu. **Back** hủy thao tác xem thử và giữ nguyên ảnh đang dùng. Bản cập nhật giữ nguyên ảnh cá nhân và ảnh phong cảnh 4K đã chọn.

Khi cài mới hoặc khi nền cũ không còn trong bộ ảnh, ứng dụng dùng Núi Cook. Nếu đã chọn một trong ba ảnh bên dưới hoặc ảnh cá nhân, lựa chọn đó được giữ nguyên khi cập nhật cùng mã gói và chữ ký.

| Ảnh trong TV Style | Tác giả | Ảnh gốc |
| --- | --- | --- |
| Núi Cook | Nick Da Fonseca | [Unsplash](https://unsplash.com/photos/lzVW4pEEcqk) |
| Thung lũng Funes | Luca Bravo | [Unsplash](https://unsplash.com/photos/Yq9MFJpafAg) |
| Đồng quê Thụy Điển | Peter van der Meulen | [Unsplash](https://unsplash.com/photos/4jJ9dzUd4zg) |

Ba ảnh JPEG 3840 × 2160 được tích hợp sẵn nên có thể xem và chọn khi TV ngoại tuyến.

Menu sử dụng ảnh nhỏ 192 × 108 và bản xem trước 1280 × 720. Khi xuất hình nền cho Projectivy, ứng dụng vẽ thẻ lên ảnh 4K đã chọn. Nếu thiếu bộ nhớ, ứng dụng thử xuất ở 1920 × 1080 rồi 1280 × 720. Độ phân giải hiển thị cuối cùng còn phụ thuộc hệ thống Android TV và Projectivy.

## Chọn nơi xem thời tiết

1. Để dùng mạng thay cho danh sách có sẵn, nhấn **OK** ở **Tự nhận diện qua IP** để lấy gợi ý từ [ipwho.is](https://ipwhois.io/documentation). Dịch vụ này thấy IP công khai của mạng TV. Nếu nhà mạng định tuyến qua tỉnh khác hoặc có VPN, gợi ý có thể sai.
2. Hoặc chọn **Dùng vị trí của TV**. Nếu TV hỗ trợ và bạn cho phép vị trí gần đúng, ứng dụng chọn địa điểm gần nhất trong danh sách có sẵn, tối đa 30 km. TV Style chỉ dùng tọa độ trung tâm của địa điểm này để lấy dự báo. Không yêu cầu vị trí chính xác hay quyền định vị trong nền.
3. **Chọn tỉnh, thành** hoạt động ngoại tuyến. **Tìm theo tên** ưu tiên danh sách có sẵn. Nếu không có kết quả hoặc bạn bấm **Tìm thêm trên mạng**, tên đã nhập được gửi tới [Open-Meteo Geocoding](https://open-meteo.com/en/docs/geocoding-api). Dữ liệu trực tuyến có thể dùng địa danh cũ hoặc thiếu một số địa điểm.
4. Kiểm tra tên rồi chọn **Dùng địa điểm này**. TV lưu tên và tọa độ dự báo đã xác nhận. Lần sau TV dùng lại lựa chọn đó. Đổi nơi xem ở **Widget thời tiết → Vị trí → Địa điểm dự báo** khi bật thời tiết. **Back** hủy lựa chọn đang xem.
5. Chọn **Để sau** nếu chưa muốn chọn. TV chưa lấy dự báo khi chưa có địa điểm. Chế độ **Chỉ lịch** bỏ qua bước chọn nơi và không gửi yêu cầu thời tiết.

TV Style không tự tra cứu lại IP hay theo dõi vị trí. Khi lấy dự báo, ứng dụng gửi tọa độ địa điểm đã lưu tới Open-Meteo. Tra cứu theo mạng và dữ liệu dự báo cần Internet. Danh sách địa điểm có sẵn dùng dữ liệu GeoNames. Xem nguồn dữ liệu, giấy phép và phạm vi thử nghiệm trong `NOTICE.md`.

## Chọn biểu tượng thời tiết

1. Mở **TV Style → Widget thời tiết → Kiểu thẻ → Kiểu biểu tượng**. Mục này chỉ hiện khi bật thời tiết.
2. Dùng các phím mũi tên xem trước từng mẫu. Dấu tích cho biết bộ đã lưu. Dãy mẫu dưới ảnh nền minh họa ngày, đêm và các điều kiện thời tiết khác nhau, kể cả khi TV chưa có dữ liệu.
3. Nhấn **OK** để lưu hoặc **Back** để hủy. Chọn **Mặc định** ở hàng đầu để dùng lại bộ cũ.
4. Để chỉnh cỡ hoặc ẩn hiện biểu tượng chính, vào **Nội dung thẻ → Thời tiết hiện tại → Biểu tượng thời tiết**. Nếu đã ẩn biểu tượng, bấm ↑ rồi **OK** để hiện lại. Đổi kiểu vẫn giữ cỡ và trạng thái ẩn hiện.

Ngoài kiểu mặc định còn có Nét mảnh, Nét màu, Pha lê, Hoàng hôn, Ngọc bích, Kẹo dẻo, Giấy gấp, Điểm ảnh, Huy hiệu và Truyện tranh. TV vẽ các biểu tượng trực tiếp, không cần tải thêm gói ảnh.

## Chỉnh chữ khi nền thẻ trong

1. Mở **TV Style → Widget thời tiết → Kiểu thẻ → Độ nét nội dung**. Thẻ hiện toàn màn hình cùng thanh điều chỉnh.
2. Bấm ← hoặc → để giảm hoặc tăng từng 10%. Mức mặc định là 50%. Thử 60–70% trên ảnh sáng. Mức 0% tắt viền, vẫn giữ nguyên chữ và biểu tượng.
3. Bấm **OK** để lưu hoặc **Back** để hủy. Mức đã lưu dùng chung cho các bố cục. Muốn đổi riêng độ đậm của nền, vào **Kiểu thẻ → Độ đậm nền thẻ**.

Ứng dụng bỏ bóng mờ ở chữ, dùng viền tương phản mảnh và tăng nhẹ độ dày nét chữ. Viền rõ hơn khi nền thẻ trong. Ảnh nền gốc được giữ nguyên. TV Style vẽ chữ trực tiếp lên ảnh xuất cho Projectivy. Ảnh cá nhân vẫn được xuất ở độ phân giải Full HD.

## Cài đặt

1. Mở `TV-Style-Projectivy-v2.21-public.apk` trên Android TV hoặc Google TV từ Android 6. Nếu đang dùng 2.3, 2.4, 2.5, 2.6, 2.7, 2.8, 2.9, 2.10, 2.11, 2.12, 2.12.1, 2.13, 2.14, 2.15, 2.16, 2.17, 2.18, 2.19 hoặc từ 2.20 đến 2.21-test cùng chữ ký, chọn **Cập nhật** để giữ thiết lập. Bản 2.2 dùng mã ứng dụng khác.
2. Mở **TV Style**. Dùng remote để chọn nơi xem thời tiết, hình nền và chỉnh thẻ.
3. Trong **Projectivy → Cài đặt → Giao diện → Hình nền → Hình nền launcher → Plugins**, chọn **TV Style · 2.21**. Nếu TV có hai biểu tượng giống nhau, hãy mở phần cài đặt của nguồn này trong Projectivy.

## Dùng remote

- Dùng ←/→ để di chuyển giữa các thẻ. Bấm ↑/↓ để đổi hàng và giữ nguyên cột. Nhấn **OK** để mở mục có viền vàng. **Back** đưa con trỏ về mục vừa mở.
- **Hình nền** gồm **Chọn hình nền có sẵn**, **Nhận ảnh từ điện thoại** và **Ảnh có trên TV**. Từ thẻ đầu tiên, nhấn → rồi **OK** để mở mã QR.
- Trong **Widget thời tiết**, chọn **Vị trí** để đặt thẻ trên màn hình hoặc đổi địa điểm dự báo. Chế độ chỉ lịch ẩn phần chọn địa điểm.
- **Nội dung thẻ** cho phép chọn chế độ hiển thị, tùy chỉnh từng thành phần và làm mới thời tiết. Các mục chỉ hiện khi mẫu và chế độ hỗ trợ.
- **Kiểu thẻ** gồm mẫu, cỡ, nền thẻ, màu chữ, độ nét và kiểu biểu tượng. Độ đậm và bo góc nằm trong **Nền thẻ**.
- Từ hàng dưới, nhấn ↓ để đến **Xem toàn màn hình**. Nút **Đặt lại giao diện** nằm bên phải và cần xác nhận. Nhấn ↑ để quay lại cột vừa chọn.
- Khi xem trước, viền vàng chỉ mục đang trỏ, dấu tích chỉ mục đã lưu. Nhấn **OK** để áp dụng hoặc **Back** để giữ nguyên.

## Gửi ảnh từ điện thoại

1. Trên TV, chọn **Nhận ảnh từ điện thoại** để tạo mã QR dùng một lần trong 5 phút.
2. Quét mã bằng camera điện thoại có Wi-Fi hoặc 4G/5G. Trang [Gửi ảnh lên TV](https://anh.mivinhphuc.vn) cho phép chọn tối đa 6 ảnh mỗi lượt qua mã QR. Khi mở trực tiếp, trang chỉ hiện hướng dẫn.
3. Chọn ảnh, xem trước rồi nhấn **Gửi**. Điện thoại chuyển ảnh sang JPEG 1280 × 720 và mã hóa AES-GCM trước khi gửi. Chỉ cho người được phép gửi xem mã QR vì mã chứa khóa giải mã.
4. Trên TV, xem từng ảnh bằng remote rồi bấm **Lưu** hoặc **Từ chối**. Nếu mất kết nối hoặc hết hạn, mở lại mục nhận ảnh để lấy mã mới.
5. Ảnh đã duyệt nằm trong thư mục công khai `Download/TV Style`. Người dùng và ứng dụng khác có quyền đọc ảnh trên TV có thể xem các ảnh này. Mỗi lần lưu tạo tên riêng, kể cả khi gửi lại cùng một ảnh. Bấm **Ảnh có trên TV** để chọn ảnh mới bằng phím mũi tên và **OK**. Lưu xong, TV vẫn giữ hình nền hiện tại cho tới khi anh chọn ảnh khác.

## Hình nền

- Có thể chọn một trong ba ảnh phong cảnh 4K hoặc mở **Ảnh có trên TV**. Ảnh mới nhận được xếp trước. Với ảnh ở thư mục công khai do bản cũ tạo, hãy cấp quyền xem ảnh nếu TV yêu cầu.
- Android 10 trở lên dùng MediaStore Downloads. Android 6–9 cần cấp quyền ghi khi lưu vào thư mục công khai. Nút **Cho phép xem ảnh** trong thư viện dùng để xem thêm các ảnh khác trên TV. Ứng dụng không yêu cầu quyền truy cập mọi tệp.
- Khi chọn một ảnh trong thư viện, TV tạo bản nền JPEG 1280 × 720 riêng, giữ nguyên tệp gốc. Có thể mở thư mục Download bằng ứng dụng quản lý tệp trên TV nếu có.

## Chỉnh thẻ

Vào **Widget thời tiết → Kiểu thẻ → Mẫu thẻ**, dùng ←/→ để xem thử từng kiểu và ↑/↓ để chuyển nhanh giữa 7 nhóm, mỗi nhóm gồm 4 bố cục. Nhấn **OK** để lưu hoặc **Back** để giữ bố cục cũ.

Hai nhóm đầu giữ 8 kiểu cũ. Năm nhóm tiếp theo giữ số thứ tự của bộ mẫu tham khảo. Mỗi kiểu được vẽ riêng cho TV bằng dữ liệu của ứng dụng.

| Mẫu | Điểm nổi bật |
| --- | --- |
| 01 đến 04 | Đồng hồ và hai lịch, nhiệt độ lớn, kính mờ, lịch hai cột |
| 05 đến 08 | Đồng hồ chia ô, mặt số lật, dải nhiệt ba ngày, bảng dọc |
| 09 đến 12 | Bảy giờ nền sáng, dải ngày và đêm, tám mốc giờ, viền vàng |
| 13 đến 16 | Đồi và mây, khung trời mưa, la bàn gió, trời chuyển sắc |
| 17 đến 20 | Năm ngày, mưa bốn ngày, đường nhiệt độ cao và thấp, nhiệt độ và khả năng mưa theo giờ |

**Dữ liệu và đồng hồ.** Dự báo gồm tối đa 24 giờ và 5 ngày kế tiếp. Sau khi nâng cấp, dữ liệu theo giờ sẽ có ở lần lấy dự báo mới thành công. Khi thiếu dữ liệu, ứng dụng vẫn có thể hiển thị lịch và số liệu đã có. Các mẫu 01, 05, 06, 07, 08 dùng giờ Việt Nam (UTC+7). Mẫu 06 có mặt số kiểu đồng hồ lật. Hình nền là ảnh tĩnh. Khi màn hình đang bật và Projectivy đã đọc ảnh, TV Style đề nghị cập nhật ở phút tiếp theo. Đồng hồ có thể chậm nếu launcher chưa lấy lại ảnh.

**Tám kiểu cũ và các tùy chọn chung**

- **Ngang** đặt thời tiết và lịch cạnh nhau. **Dọc** xếp lịch dưới phần thời tiết. **Tối giản** mặc định ẩn nền thẻ. **Đầy đủ** thêm độ ẩm, khoảng nhiệt độ, khả năng mưa cao nhất trong ngày và dự báo ba ngày tiếp theo khi có dữ liệu.
- **Thanh gọn** xếp thông tin thành một dải mỏng để dành chỗ cho ảnh nền.
- **Lịch lớn** làm nổi bật ngày trong tháng, đặt thời tiết ở bên phải khi bật cả lịch và thời tiết.
- **Căn giữa** đặt biểu tượng phía trên nhiệt độ và căn các dòng chữ theo trục giữa.
- **Dự báo dọc** dành một dòng cho mỗi ngày trong ba ngày tiếp theo khi có dữ liệu.
- **Vị trí** có chín lựa chọn. Trong **Di chuyển bằng remote**, dùng bốn phím mũi tên và giữ phím để đi nhanh hơn. Bấm **OK** để lưu, **Back** để hủy.
- Dùng **←/→** để thay đổi cỡ thẻ (50–150%), độ đậm nền (0% trong suốt đến 100% đặc), bo góc và cỡ từng thành phần. Trong mỗi thành phần, **↓** ẩn và **↑** hiện ở cỡ mặc định. Bấm **OK** để lưu, **Back** để hủy. Có thể chọn màu sẵn hoặc nhập mã RGB sáu ký tự.
- Để ẩn cả nhóm, vào **Nội dung thẻ → Chế độ hiển thị**, rồi chọn **Chỉ lịch (ngoại tuyến)** hoặc **Chỉ thời tiết**. Chế độ chỉ lịch bỏ qua yêu cầu dữ liệu thời tiết. Lịch âm tính tại TV theo UTC+7, hỗ trợ 2000–2050 và tháng nhuận. Ngày trên màn hình chính đổi khi Projectivy yêu cầu làm mới hình nền.
- **Đặt lại giao diện** khôi phục thông số mặc định. Các ảnh đã lưu vẫn có trong mục **Hình nền**.

Dự báo cho địa điểm đã chọn dùng [Open-Meteo](https://open-meteo.com/en/terms) qua HTTPS cho mục đích cá nhân phi thương mại. Xem thêm `NOTICE.md`.

## Build và kiểm thử

Dùng JDK 21, Android SDK Platform 35, Build Tools 35.0.0 và zip. Đặt `ANDROID_JAR`, `BUILD_TOOLS`, `WEATHER_KEYSTORE` và `WEATHER_STOREPASS`, sau đó chạy `./build.sh`. Khóa PKCS12 dùng alias `weather`. Khóa ký nằm ngoài mã nguồn. Các bản cập nhật sau cần giữ mã gói và chữ ký.

Sau khi build, trỏ `JSON_JAR` đến bản org.json tương thích Android (ví dụ com.vaadin.external.google:android-json:0.0.20131108.vaadin1). Chạy từng bài kiểm thử trong JVM riêng.

```bash
mkdir -p out/tests
test_classpath="out/classes:$JSON_JAR:$ANDROID_JAR"
javac --release 8 -encoding UTF-8 -cp "$test_classpath" -d out/tests tests/*.java
for test in AppearanceSmoke CalendarSmoke FolderSmoke ForecastSmoke ExtendedForecastSmoke PlaceSmoke WeatherSmoke
do
    java -cp "out/tests:$test_classpath" "com.tvstyle.app.$test"
done
```

### Kiểm tra tốc độ cung cấp ảnh cho Projectivy

Bài đo riêng `tests/android/Perf27.java` dùng Linux, JDK 21, JUnit 4.13.2, Robolectric 4.14.1 với thư viện Android 15 và chế độ đồ họa native. Đặt `ROBO_CP` thành classpath chứa JUnit, Robolectric và các thư viện phụ thuộc. Sau khi build, có thể dùng chính APK làm nguồn tài nguyên cho bài đo.

```bash
mkdir -p out/perf
javac -encoding UTF-8 -proc:none -cp "out/classes:$ROBO_CP:$ANDROID_JAR" -d out/perf tests/android/Perf27.java
java --add-opens=java.base/java.io=ALL-UNNAMED -Djava.awt.headless=true -Dsample.version=2.21 \
  -Dsample.asset="$PWD/out/TV-Style-Projectivy-v2.21-public.apk" \
  -cp "out/perf:out/classes:$ROBO_CP:$ANDROID_JAR" org.junit.runner.JUnitCore com.tvstyle.app.Perf27
```

Bài đo dùng một ảnh 4K với lịch ngoại tuyến, mô phỏng Projectivy gọi dịch vụ ngay sau khi lưu hoặc khi nhận tín hiệu. So sánh thời gian từ lúc lưu đến khi nhận phản hồi (`total`) và riêng thời gian phục vụ lần gọi đầu (`first`). Kiểm tra `readyAtSignal` để xác định ảnh mới đã sẵn sàng khi gửi tín hiệu và `noRewrite` để kiểm tra các lần lấy lại cùng ảnh. Bài đo kết thúc ở phản hồi của plugin, trước khi launcher hiển thị trên màn hình TV.

### Kiểm thử ứng dụng

Dùng Bash trên Linux với JDK 21. Đặt `JAVA_HOME` tới thư mục JDK và `ANDROID_JAR` tới android.jar API 35. Biến `ROBO_CP` chứa classpath tuyệt đối cho Robolectric 4.14.1, JUnit 4 và các phụ thuộc. Biến `ROBO_PLATFORM` trỏ tới thư mục chứa android-all-instrumented-14-robolectric-10818077-i7.jar và android-all-instrumented-15-robolectric-12650502-i7.jar.

Sau khi build, chạy lần lượt các lệnh sau.

```bash
bash tests/run-tv.sh
bash tests/run-package.sh
bash tests/run-refresh.sh
```

Bộ kiểm thử dùng dữ liệu mẫu ngoại tuyến trên Android 14 và 15 mô phỏng. Các bài thử bao gồm điều hướng hai hàng bằng remote, chọn ảnh và mẫu, địa điểm dự báo, kiểm tra thành phần trong APK và nhận ảnh 4K qua dịch vụ hình nền. Các trường hợp cập nhật gồm dự báo trùng, đổi nhiệt độ, máy chủ trả lỗi, cảnh báo hết hạn và đồng hồ sang phút mới.
