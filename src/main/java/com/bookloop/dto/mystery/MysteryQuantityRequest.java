package com.bookloop.dto.mystery;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record MysteryQuantityRequest(
        @NotNull(message = "Bạn chưa nhập số lượng")
        @Min(value = 0, message = "Số lượng không được âm")
        @Max(value = 100000, message = "Số lượng quá lớn")
        Integer soLuong
) {
}
