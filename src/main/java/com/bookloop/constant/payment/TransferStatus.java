package com.bookloop.constant.payment;

public enum TransferStatus {
    /** Khoản chi cho cửa hàng đang giữ lại tới hết hạn trả hàng của khách. */
    TAM_GIU,
    /** Chưa biết chuyển vào tài khoản nào: chờ khách nhập tài khoản nhận hoàn tiền. */
    CHO_THONG_TIN,
    /** Đã đủ thông tin, chờ Quản lý chuyển khoản. */
    CHO_XU_LY,
    /** Quản lý đã chuyển khoản và xác nhận. */
    DA_CHUYEN,
    /** Khoản chi bị hủy vì khách đã trả hàng. */
    DA_HUY
}
