package com.bookloop.dto.membership;

import jakarta.validation.constraints.NotNull;

public record PurchasePlanRequest(
        @NotNull(message = "Bạn chưa chọn gói hội viên")
        Integer maGoi
) {
}
