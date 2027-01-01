package com.bookloop.dto.game;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record GiftRequest(
        @NotNull(message = "Bạn chưa chọn thẻ muốn tặng")
        Integer maTheTang,
        @NotBlank(message = "Bạn chưa nhập email người nhận")
        @Email(message = "Email người nhận không hợp lệ")
        String email
) {
}
