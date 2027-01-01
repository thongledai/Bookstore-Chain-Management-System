package com.bookloop.dto.membership;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;

import java.time.LocalDate;

public record BirthdayRequest(
        @NotNull(message = "Bạn chưa nhập ngày sinh")
        @Past(message = "Ngày sinh phải ở trong quá khứ")
        LocalDate ngaySinh
) {
}
