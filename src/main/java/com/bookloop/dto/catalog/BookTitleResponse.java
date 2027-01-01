package com.bookloop.dto.catalog;

import com.bookloop.entity.catalog.BookTitle;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record BookTitleResponse(
        Integer maTuaSach,
        Integer maDM,
        String tenDanhMuc,
        String tenSach,
        String tacGia,
        String nhaXuatBan,
        Integer namXuatBan,
        BigDecimal giaGoc,
        String moTaChiTiet,
        String hinhAnhUrl,
        String trangThaiBan,
        LocalDateTime ngayTao,
        String trangThaiDuyet,
        String lyDoTuChoi,
        String tenCuaHangDeXuat,
        List<String> mucDich,
        String trinhDo,
        Integer soTrang
) {
    public static BookTitleResponse from(BookTitle t) {
        return new BookTitleResponse(t.getMaTuaSach(), t.getDanhMuc().getMaDM(), t.getDanhMuc().getTenDanhMuc(),
                t.getTenSach(), t.getTacGia(), t.getNhaXuatBan(), t.getNamXuatBan(), t.getGiaGoc(),
                t.getMoTaChiTiet(), t.getHinhAnhUrl(), t.getTrangThaiBan(), t.getNgayTao(),
                t.daDuyet() ? "DA_DUYET" : t.getTrangThaiDuyet(), t.getLyDoTuChoi(),
                t.getCuaHangDeXuat() == null ? null : t.getCuaHangDeXuat().getTenCuaHang(),
                t.mucDichDoc().stream().sorted().map(Enum::name).toList(),
                t.getTrinhDo() == null ? null : t.getTrinhDo().name(), t.getSoTrang());
    }
}
