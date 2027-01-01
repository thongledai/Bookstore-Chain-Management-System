package com.bookloop.dto.membership;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record SavePlanRequest(
        @NotNull(message = "Bạn chưa nhập giá gói")
        @DecimalMin(value = "1000", message = "Giá gói từ 1.000 đ")
        @DecimalMax(value = "100000000", message = "Giá gói tối đa 100.000.000 đ")
        BigDecimal gia,
        boolean dangBan
) {
}
