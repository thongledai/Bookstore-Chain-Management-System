package com.bookloop.dto.order;

import java.math.BigDecimal;

public record MysteryBagResponse(
        String theLoai,
        BigDecimal giaTui,
        BigDecimal giaTriCamKet,
        BigDecimal tongGiaTri,
        boolean daMo,
        boolean coTheMo
) {
}
