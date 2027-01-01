package com.bookloop.dto.membership;

import jakarta.validation.constraints.NotNull;

public record PurchasePlanRequest(
        @NotNull(message = "Vui lòng chọn gói hội viên")
        Integer maGoi
) {
}
