# BookLoop – sàn thương mại điện tử bán sách

Spring Boot, Java 21, SQL Server, Thymeleaf + Bootstrap.

## Chạy dự án

1. Tạo database mới (đối chiếu tiếng Việt để lưu đúng dấu):
   ```sql
   CREATE DATABASE bookloop_db COLLATE Vietnamese_CI_AS;
   ```
2. Sao chép `env.example` thành `.env`, điền giá trị. `JWT_SECRET` là bắt buộc, tạo bằng `openssl rand -base64 48`.
3. Chạy `./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`). Bảng được tạo tự động ở lần chạy đầu.

Muốn dùng tiếp database cũ (bản oldbook hoặc bản BookLoop bán sách cũ): sao lưu, đặt lại `DB_URL`, chạy `docs/nang-cap-db-cu.sql` rồi mới khởi động.

## Cơ chế sàn

| Việc | Cách hoạt động |
|---|---|
| Mở gian hàng | Khách tự đặt tên cửa hàng (không trùng), Quản lý duyệt |
| Sửa thông tin cửa hàng | Thông tin mới chờ duyệt, cửa hàng vẫn bán bằng thông tin cũ |
| Tạm khóa cửa hàng | Quản lý khóa kèm lý do: sách bị ẩn, không nhận đơn mới, đơn cũ vẫn xử lý |
| Giá bán | Người bán tự đặt (từ 1.000 đ). Giá bìa chỉ để tham khảo. Đổi giá không cần duyệt lại |
| Tựa sách | Dùng chung toàn sàn. Người bán đề xuất tựa mới, Quản lý duyệt. Mỗi cửa hàng đăng một tựa một lần |
| Video và Lật thử sách | Cửa hàng đăng video ngắn (giới thiệu hoặc quảng cáo) hoặc bài viết ngắn về sách đang bán, Quản lý duyệt trước khi hiển thị. Bài lật thử dài tối đa 3.000 ký tự, mô tả video 600. Trang chi tiết sách hiện video thành một hàng riêng (bấm vào để mở trang xem video) và các bài lật thử của cuốn đó. Ai đăng nhập cũng thả tim và bình luận được; bình luận hiện ngay, người viết, cửa hàng đăng bài và Quản lý xóa được |
| Tìm sách theo nhu cầu | Khách trả lời 4 câu; sách được chấm theo nhãn: mục đích 40, trình độ 25, thời gian 20, khoảng giá 15 (xem `BookNeedMatcher`). Thời gian đọc ước theo số trang và độ khó (40, 30 hoặc 20 trang mỗi giờ), so với số phút đọc mỗi ngày nhân số ngày khách có. Câu bỏ qua không tính. Chỉ gợi ý sách hợp từ 50% |
| Bingo đọc sách | Mỗi khách một bảng 5x5 theo mùa 3 tháng (theo quý). Sách tính khi đơn giao thành công, mỗi dòng sách trong đơn một ô. Cứ 3 ô có một thẻ, đủ một đường có quà. Trả hàng thì bỏ đánh dấu, thu lại thẻ và quà chưa dùng. Quản lý sửa kho nhiệm vụ và mức thưởng ở Quản lý → Bingo đọc sách. Luật chơi nằm trong `service/game` |
| Hội viên | Gói tháng và gói năm, trả bằng chuyển khoản, gia hạn thì nối tiếp thời gian. Mỗi tháng hội viên (tính từ ngày mua) có 3 lượt freeship và 2 voucher 10.000 đ, không cộng dồn. Sách hết hàng có lại thì giữ 24 giờ cho hội viên theo thứ tự đăng ký. Quà sinh nhật mỗi năm một lần, nhận trong tháng sinh. Mốc quà bí mật tính số cuốn đã giao trong thời gian là hội viên, trả hàng thì trừ; khách chỉ thấy quà là gì sau khi Quản lý đánh dấu Đã giao. Quản lý sửa giá, mốc, quà và cập nhật việc gửi quà ở Quản lý → Hội viên. Luật nằm trong `service/membership` |
| Túi mù sách | Khách trả 100.000 đ, server chọn ngẫu nhiên một hoặc nhiều cuốn của cùng một cửa hàng có tổng giá bán từ 100.000 đ trở lên nên khách không lỗ (mỗi túi không ghép quá 150.000 đ, Quản lý chỉnh được), bỏ qua tựa khách đã mua. Cửa hàng phải đồng ý điều kiện rồi mới đăng ký sách ở Túi mù; đổi giá hoặc khoảng giá trị thì phải đồng ý lại. Phía khách không có tên sách cho tới khi đơn đã giao và khách bấm Mở túi. Túi mù chỉ dùng được voucher giảm phí vận chuyển hoặc freeship. Khiếu nại dùng chung luồng trả hàng. Quản lý chỉnh ở Quản lý → Túi mù sách. Luật nằm trong `service/mystery`, dữ liệu mẫu ở `docs/du-lieu-mau-tui-mu.sql` |
| Tiền bán hàng | Sàn trừ hoa hồng, tạm giữ `RETURN_WINDOW_DAYS` ngày, sau đó Quản lý chuyển cho cửa hàng |
| Trả hàng | Khách gửi yêu cầu trong thời hạn trên; bị từ chối hoặc cửa hàng im lặng 48 giờ thì khiếu nại lên sàn. Cửa hàng nhận lại sách thì khách được hoàn tiền sách (không gồm phí vận chuyển) |
| Vận chuyển | Mỗi hãng đăng nhập bằng tài khoản riêng, chỉ thấy và cập nhật đơn của hãng mình |

Tài khoản cho hãng vận chuyển: Quản lý → Đơn vị vận chuyển → **Tài khoản & link**.

Tựa sách tạo trước khi có chức năng tìm theo nhu cầu chưa có nhãn nên không được gợi ý. Vào Quản lý → Danh mục và tựa sách, mở từng tựa có dấu **Chưa gắn nhãn nhu cầu** để bổ sung.

Video tải lên Cloudinary, nên phải điền `CLOUDINARY_*` trong `.env` mới đăng được.
