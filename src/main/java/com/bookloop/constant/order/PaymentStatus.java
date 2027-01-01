package com.bookloop.constant.order;

/** Dùng cho cả đơn tổng lẫn đơn của từng cửa hàng. COD thì giao xong mới tính là đã trả. */
public enum PaymentStatus {
    CHO_THANH_TOAN,
    DA_THANH_TOAN,
    /** Có cửa hàng đã giao và thu tiền, có cửa hàng thì chưa */
    THANH_TOAN_MOT_PHAN,
    /** Hủy hoặc hoàn hết nên không thu được đồng nào */
    KHONG_THANH_TOAN
}
