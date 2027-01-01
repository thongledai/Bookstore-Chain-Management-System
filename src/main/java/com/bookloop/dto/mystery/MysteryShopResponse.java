package com.bookloop.dto.mystery;

import java.math.BigDecimal;
import java.util.List;

public record MysteryShopResponse(
        boolean dangBat,
        BigDecimal giaTui,
        BigDecimal giaTriToiThieu,
        BigDecimal giaTriToiDa,
        BigDecimal phiSanMacDinh,
        boolean dangThamGia,
        boolean canDongYLai,
        List<Item> sach
) {

    public record Item(Integer maSach, String tenSach, String hinhAnhUrl, String danhMuc, BigDecimal giaBan,
                       int soLuongTon, int soLuongTuiMu, boolean ghepDuoc) {
    }
}
