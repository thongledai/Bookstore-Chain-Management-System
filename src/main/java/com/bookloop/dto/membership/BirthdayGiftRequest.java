package com.bookloop.dto.membership;

import com.bookloop.constant.membership.BirthdayGift;
import jakarta.validation.constraints.NotNull;

public record BirthdayGiftRequest(
        @NotNull(message = "Vui lòng chọn quà")
        BirthdayGift loai,
        @NotNull(message = "Vui lòng chọn địa chỉ nhận quà")
        Integer maDiaChi
) {
}
