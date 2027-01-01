package com.bookloop.dto.catalog;

import com.bookloop.constant.catalog.PostStyle;
import jakarta.validation.constraints.*;
import org.springframework.web.multipart.MultipartFile;

/** Gửi dạng multipart. Chọn kiểu nào thì ra bài video hay bài lật thử. */
public record BookPostRequest(
        @NotNull(message = "Bạn chưa chọn sách") @Positive(message = "Sách không hợp lệ") Integer maSach,
        @NotNull(message = "Bạn chưa chọn kiểu nội dung") PostStyle kieu,
        @NotBlank(message = "Tiêu đề không được để trống")
        @Size(min = 5, max = 120, message = "Tiêu đề từ 5 đến 120 ký tự") String tieuDe,
        @NotBlank(message = "Nội dung không được để trống")
        @Size(min = 20, max = 3000, message = "Nội dung từ 20 đến 3.000 ký tự") String noiDung,
        MultipartFile video
) {
}
