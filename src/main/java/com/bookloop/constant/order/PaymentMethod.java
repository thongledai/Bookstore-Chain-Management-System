package com.bookloop.constant.order;

/** Cách trả tiền của cả đơn (cột phuong_thuc_tt) */
public enum PaymentMethod {
    /** Hãng thu tiền lúc giao */
    COD,
    /** Khách chuyển vào tài khoản sàn, tiền về rồi mới có đơn */
    CHUYEN_KHOAN;

    public static boolean isPrepaid(String phuongThuc) {
        return CHUYEN_KHOAN.name().equals(phuongThuc);
    }
}
