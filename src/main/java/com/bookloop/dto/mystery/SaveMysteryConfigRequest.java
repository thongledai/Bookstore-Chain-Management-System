package com.bookloop.dto.mystery;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record SaveMysteryConfigRequest(
        @NotNull(message = "Bạn chưa nhập giá túi")
        @DecimalMin(value = "1000", message = "Số tiền từ 1.000 đ")
        @DecimalMax(value = "1000000", message = "Số tiền tối đa 1.000.000 đ")
        @Digits(integer = 7, fraction = 0, message = "Số tiền phải là số nguyên")
        BigDecimal giaTui,
        @NotNull(message = "Bạn chưa nhập giá trị tối thiểu")
        @DecimalMin(value = "1000", message = "Số tiền từ 1.000 đ")
        @DecimalMax(value = "1000000", message = "Số tiền tối đa 1.000.000 đ")
        @Digits(integer = 7, fraction = 0, message = "Số tiền phải là số nguyên")
        BigDecimal giaTriToiThieu,
        @NotNull(message = "Bạn chưa nhập giá trị tối đa")
        @DecimalMin(value = "1000", message = "Số tiền từ 1.000 đ")
        @DecimalMax(value = "1000000", message = "Số tiền tối đa 1.000.000 đ")
        @Digits(integer = 7, fraction = 0, message = "Số tiền phải là số nguyên")
        BigDecimal giaTriToiDa,
        boolean dangBat
) {
}
