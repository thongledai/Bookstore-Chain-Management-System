package com.bookloop.dto.catalog;

import com.bookloop.constant.catalog.ReadingLevel;
import com.bookloop.constant.catalog.ReadingPurpose;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

public record BookTitleRequest(
        @NotNull(message = "Danh mục không được để trống") @Positive Integer maDM,
        @NotBlank(message = "Tên sách không được để trống") @Size(max = 255) String tenSach,
        @NotBlank(message = "Tác giả không được để trống") @Size(max = 255) String tacGia,
        @NotBlank(message = "Nhà xuất bản không được để trống") @Size(max = 255) String nhaXuatBan,
        @NotNull(message = "Năm xuất bản không được để trống") @Min(1) @Max(9999) Integer namXuatBan,
        @NotNull(message = "Giá bìa không được để trống") @DecimalMin(value = "0.01", message = "Giá bìa phải lớn hơn 0")
        @Digits(integer = 13, fraction = 2) BigDecimal giaGoc,
        @NotBlank(message = "Mô tả chi tiết không được để trống") @Size(max = 10000) String moTaChiTiet,
        @NotBlank(message = "Hình ảnh không được để trống") @Size(max = 500) String hinhAnhUrl,
        @NotEmpty(message = "Chọn ít nhất một mục đích đọc")
        List<@NotNull(message = "Mục đích đọc không hợp lệ") ReadingPurpose> mucDich,
        @NotNull(message = "Độ khó không được để trống") ReadingLevel trinhDo,
        @NotNull(message = "Số trang không được để trống")
        @Min(value = 1, message = "Số trang phải từ 1 đến 10000")
        @Max(value = 10000, message = "Số trang phải từ 1 đến 10000") Integer soTrang
) {
}
