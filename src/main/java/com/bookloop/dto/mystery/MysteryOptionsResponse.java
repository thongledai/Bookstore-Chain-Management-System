package com.bookloop.dto.mystery;

import java.math.BigDecimal;
import java.util.List;

public record MysteryOptionsResponse(
        boolean dangBat,
        BigDecimal giaTui,
        BigDecimal giaTriToiThieu,
        BigDecimal giaTriToiDa,
        int soNgayKhieuNai,
        boolean conTui,
        List<Option> theLoai
) {

    public record Option(Integer maDM, String ten, boolean conTui) {
    }
}
