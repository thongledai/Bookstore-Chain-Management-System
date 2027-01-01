package com.bookloop.service.payment;

/**
 * Phiên thanh toán đổi trạng thái thì phát ra, trang quét mã nhận được ngay.
 *
 * @param maTK     khách đang mở trang thanh toán
 * @param maPhien  phiên vừa đổi
 * @param trangThai tên của PaymentSessionStatus mới
 */
public record PaymentSessionChangedEvent(Integer maTK, Integer maPhien, String trangThai) {
}
