package com.bookloop.dto.mystery;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MysteryOrderRequest(
        Integer maDM,
        @NotNull(message = "Vui lòng chọn địa chỉ giao hàng")
        Integer maDiaChi,
        @NotNull(message = "Vui lòng chọn đơn vị vận chuyển")
        Integer maDVVC,
        @Size(max = 1000, message = "Ghi chú không được vượt quá 1000 ký tự")
        String ghiChu,
        @Size(max = 50, message = "Mã voucher tối đa 50 ký tự")
        String codeVoucher
) {
}
