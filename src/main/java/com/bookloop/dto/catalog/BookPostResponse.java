package com.bookloop.dto.catalog;

import com.bookloop.entity.catalog.Book;
import com.bookloop.entity.catalog.BookPost;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BookPostResponse(
        Integer maBaiDang,
        String loai,
        String kieu,
        String tieuDe,
        String noiDung,
        String videoUrl,
        int soTim,
        int soBinhLuan,
        boolean daThich,
        String trangThaiDuyet,
        String lyDoTuChoi,
        LocalDateTime ngayTao,
        Integer maCH,
        String tenCuaHang,
        Integer maSach,
        String tenSach,
        String tacGia,
        String hinhAnhUrl,
        BigDecimal giaBan,
        BigDecimal giaBia,
        int soLuongTon
) {
    /** @param noiBo true khi trả cho cửa hàng hoặc quản lý, lúc đó mới kèm lý do từ chối */
    public static BookPostResponse from(BookPost p, boolean daThich, boolean noiBo) {
        Book s = p.getSach();
        return new BookPostResponse(p.getMaBaiDang(), p.getLoai().name(), p.getKieu().name(), p.getTieuDe(),
                p.getNoiDung(), p.getVideoUrl(), p.getSoTim(), p.getSoBinhLuan(), daThich, p.getTrangThaiDuyet(),
                noiBo ? p.getLyDoTuChoi() : null, p.getNgayTao(), s.getCuaHang().getMaCH(),
                s.getCuaHang().getTenCuaHang(), s.getMaSach(), s.getTenSach(), s.getTacGia(), s.getHinhAnhUrl(),
                s.getGiaBan(), s.getGiaBia(), s.getSoLuongTon() == null ? 0 : s.getSoLuongTon());
    }
}
