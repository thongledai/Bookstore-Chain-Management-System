package com.bookloop.constant.payment;

/** Kết quả so giao dịch ngân hàng với phiên thanh toán */
public enum ReconciliationResult {
    /** Mới nhận, chưa so xong */
    DANG_XU_LY,
    /** Khớp và đã có đơn */
    KHOP,
    /** Nội dung không có mã thanh toán, hoặc không phải tiền vào */
    KHONG_KHOP,
    /** Khớp nhưng không tạo được đơn, đã ghi nợ hoàn tiền */
    CAN_HOAN_TIEN
}
