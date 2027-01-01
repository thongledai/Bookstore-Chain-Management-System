package com.bookloop.dto.order;

import java.math.BigDecimal;
import java.util.List;

/** Tính thử đơn hàng, chưa lưu gì */
public record OrderPreview(
        BigDecimal tongThanhToan,
        List<Line> lines
) {

    public record Line(
            Integer maSach,
            int soLuong
    ) {
    }
}
