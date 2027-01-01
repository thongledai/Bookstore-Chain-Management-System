package com.bookloop.constant.catalog;

public enum ApprovalStatus {
    CHO_DUYET,
    DA_DUYET,
    TU_CHOI,
    /** Chỉ cửa hàng mới có: quản lý tạm khóa thì sách bị ẩn, không nhận đơn mới, đơn cũ vẫn chạy tiếp */
    TAM_KHOA
}
