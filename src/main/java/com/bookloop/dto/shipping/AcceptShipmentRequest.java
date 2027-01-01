package com.bookloop.dto.shipping;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Hãng nhận đơn (POST /api/shipping/{maCode}/requests).
 * Hãng đã có trên URL, mã vận đơn có từ lúc cửa hàng xác nhận nên không cần gửi.
 */
@Getter
@Setter
public class AcceptShipmentRequest {
    @NotNull
    private Integer maDHCH;

    @Size(max = 1000)
    private String ghiChuGiaoHang;
}
