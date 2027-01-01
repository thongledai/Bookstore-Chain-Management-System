package com.bookloop.dto.catalog;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record BookResponse(
        Integer maSach,
        Integer maCH,
        String tenCuaHang,
        Integer maDM,
        String tenDanhMuc,
        String tenSach,
        String tacGia,
        String nhaXuatBan,
        Integer namXuatBan,
        BigDecimal giaBia,
        BigDecimal giaBan,
        String moTaChiTiet,
        Integer soLuongTon,
        String hinhAnhUrl,
        String trangThaiDuyet,
        String trangThaiBan,
        String lyDoTuChoi,
        LocalDateTime ngayTao,
        List<String> hinhAnhUrls,
        List<String> nhanMucDich,
        String nhanTrinhDo,
        Integer soTrang
) {
}
