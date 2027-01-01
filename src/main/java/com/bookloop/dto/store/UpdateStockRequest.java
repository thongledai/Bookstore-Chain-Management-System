package com.bookloop.dto.store;

import java.math.BigDecimal;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateStockRequest(
        @NotNull(message = "Số lượng tồn không được để trống")
        @Min(value = 0, message = "Số lượng tồn không được âm") Integer soLuongTon,
        // Không gửi thì giữ giá cũ. Đổi giá không cần duyệt lại sách.
        @DecimalMin(value = "1000", message = "Giá bán phải từ 1.000 đ")
        @Digits(integer = 13, fraction = 2) BigDecimal giaBan
) {
}
