package com.bookloop.dto.mystery;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record MysteryAdminResponse(
        boolean dangBat,
        BigDecimal giaTui,
        BigDecimal giaTriToiThieu,
        BigDecimal giaTriToiDa,
        long donDangXuLy,
        long donDaGiao,
        BigDecimal doanhThu,
        BigDecimal phiSan,
        long khieuNai,
        List<Shop> cuaHang,
        List<Bag> donHang
) {

    public record Shop(String tenCuaHang, boolean dangThamGia, boolean daDongY, long soSach) {
    }

    public record Bag(Integer maDHCH, LocalDateTime ngayTao, String khachHang, String cuaHang, String theLoai,
                      BigDecimal giaTui, BigDecimal tongGiaTri, String trangThai, String tenTrangThai, boolean daMo,
                      List<String> sach, String khieuNai, String lyDoKhieuNai, boolean choSanXuLy) {
    }
}
