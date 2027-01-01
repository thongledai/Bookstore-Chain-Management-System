package com.bookloop.constant.payment;

public enum TransferStatus {
    /** Tiền của cửa hàng, giữ tới khi khách hết hạn trả hàng */
    TAM_GIU,
    /** Chưa biết chuyển vào đâu, chờ khách nhập tài khoản */
    CHO_THONG_TIN,
    /** Đủ thông tin rồi, chờ Quản lý chuyển */
    CHO_XU_LY,
    /** Quản lý bấm đã chuyển */
    DA_CHUYEN,
    /** Khách trả hàng nên không chi nữa */
    DA_HUY
}
