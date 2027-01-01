package com.bookloop.dto.store;

import com.bookloop.entity.catalog.Store;
import com.bookloop.entity.catalog.StoreChangeRequest;

import java.time.LocalDateTime;

/** Thông tin cửa hàng xin đổi, kèm thông tin đang dùng để so */
public record StoreChangeResponse(
        Integer maCH,
        String tenHienTai,
        String moTaHienTai,
        String diaChiHienTai,
        String soDienThoaiHienTai,
        String tenCuaHang,
        String moTa,
        String diaChiCH,
        Integer maTinh,
        Integer maXa,
        String diaChiChiTiet,
        String soDienThoaiCH,
        String trangThai,
        String lyDoTuChoi,
        LocalDateTime ngayGui
) {
    public static StoreChangeResponse from(StoreChangeRequest yc) {
        Store ch = yc.getCuaHang();
        return new StoreChangeResponse(ch.getMaCH(), ch.getTenCuaHang(), ch.getMoTa(),
                StoreResponse.from(ch).diaChiCH(), ch.getSoDienThoaiCH(),
                yc.getTenCuaHang(), yc.getMoTa(), yc.getDiaChiCH(),
                yc.getTinh().getMaTinh(), yc.getXa().getMaXa(), yc.getDiaChiChiTiet(), yc.getSoDienThoaiCH(),
                yc.getTrangThai(), yc.getLyDoTuChoi(), yc.getNgayGui());
    }
}
