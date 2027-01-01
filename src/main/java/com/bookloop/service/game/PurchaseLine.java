package com.bookloop.service.game;

import com.bookloop.constant.order.OrderStatus;

import java.time.LocalDateTime;

public record PurchaseLine(
        Integer maCTDH,
        Integer maDHCH,
        String trangThai,
        LocalDateTime ngayDat,
        LocalDateTime ngayGiao,
        LocalDateTime ngayHuy,
        LocalDateTime ngayHoanTra,
        BookFacts sach
) {

    public boolean daGiao() {
        return OrderStatus.DA_GIAO.name().equals(trangThai);
    }

    public boolean dangXuLy() {
        OrderStatus status = OrderStatus.fromName(trangThai);
        return status != null && !status.isFinal();
    }

    public boolean conHieuLucTai(LocalDateTime thoiDiem) {
        return (ngayHuy == null || ngayHuy.isAfter(thoiDiem))
                && (ngayHoanTra == null || ngayHoanTra.isAfter(thoiDiem));
    }
}
