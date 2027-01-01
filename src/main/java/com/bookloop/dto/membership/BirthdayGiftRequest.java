package com.bookloop.dto.membership;

import com.bookloop.constant.membership.BirthdayGift;
import jakarta.validation.constraints.NotNull;

public record BirthdayGiftRequest(
        @NotNull(message = "Bạn chưa chọn quà")
        BirthdayGift loai,
        @NotNull(message = "Bạn chưa chọn địa chỉ nhận quà")
        Integer maDiaChi
) {
}
