package com.bookloop.constant.payment;

public enum PaymentSessionStatus {
    /** Đang giữ hàng, chờ khách chuyển tiền */
    CHO_THANH_TOAN,
    /** Tiền về rồi, có đơn rồi */
    DA_THANH_TOAN,
    /** Quá giờ mà chưa thấy tiền, hàng đã trả về kho */
    HET_HAN,
    /** Khách tự hủy */
    DA_HUY,
    /** Tiền về nhưng không tạo được đơn, phải hoàn lại cho khách */
    CAN_HOAN_TIEN
}
