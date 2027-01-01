package com.bookloop.dto.catalog;

import com.bookloop.constant.catalog.PostStyle;
import jakarta.validation.constraints.*;
import org.springframework.web.multipart.MultipartFile;

/** Gửi bằng multipart. Kiểu nội dung quyết định đây là bài video hay bài "Lật thử sách". */
public record BookPostRequest(
        @NotNull(message = "Vui lòng chọn sách") @Positive(message = "Sách không hợp lệ") Integer maSach,
        @NotNull(message = "Vui lòng chọn kiểu nội dung") PostStyle kieu,
        @NotBlank(message = "Tiêu đề không được để trống")
        @Size(min = 5, max = 120, message = "Tiêu đề từ 5 đến 120 ký tự") String tieuDe,
        @NotBlank(message = "Nội dung không được để trống")
        @Size(min = 20, max = 600, message = "Nội dung từ 20 đến 600 ký tự") String noiDung,
        MultipartFile video
) {
}
