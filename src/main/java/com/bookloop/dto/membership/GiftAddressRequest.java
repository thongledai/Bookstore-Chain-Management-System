package com.bookloop.dto.membership;

import jakarta.validation.constraints.NotNull;

public record GiftAddressRequest(
        @NotNull(message = "Bạn chưa chọn địa chỉ nhận quà")
        Integer maDiaChi
) {
}
