package com.bookloop.dto.membership;

import com.bookloop.constant.membership.GiftStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record GiftStatusRequest(
        @NotNull(message = "Vui lòng chọn trạng thái")
        GiftStatus trangThai,
        @Size(max = 100, message = "Mã vận đơn tối đa 100 ký tự")
        String maVanDon
) {
}
