package com.bookloop.dto.store;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

public record CreateBookRequest(
        @NotNull(message = "Tựa sách không được để trống") @Positive Integer maTuaSach,
        @NotNull(message = "Giá bán không được để trống")
        @DecimalMin(value = "1000", message = "Giá bán phải từ 1.000 đ")
        @Digits(integer = 13, fraction = 2) BigDecimal giaBan,
        @NotNull(message = "Số lượng tồn không được để trống")
        @Min(value = 0, message = "Số lượng tồn không được âm") Integer soLuongTon,
        @NotEmpty(message = "Cần ít nhất 1 ảnh sách")
        @Size(max = 10, message = "Tối đa 10 ảnh cho mỗi sách") List<@NotBlank @Size(max = 500) String> hinhAnhUrls
) {
}
