package com.bookloop.constant.mystery;

public enum BagIssue {
    SACH_LOI("Sách bị lỗi"),
    THIEU_SACH("Thiếu sách"),
    DUOI_CAM_KET("Tổng giá trị dưới mức cam kết");

    private final String nhan;

    BagIssue(String nhan) {
        this.nhan = nhan;
    }

    public String getNhan() {
        return nhan;
    }
}
