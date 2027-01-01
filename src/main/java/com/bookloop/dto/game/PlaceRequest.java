package com.bookloop.dto.game;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record PlaceRequest(
        @NotNull(message = "Vui lòng chọn một ô")
        @Min(value = 0, message = "Ô không hợp lệ")
        @Max(value = 24, message = "Ô không hợp lệ")
        Integer viTri
) {
}
