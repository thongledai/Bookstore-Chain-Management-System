package com.bookloop.constant.catalog;

public enum ReadingDeadline {
    CUOI_TUAN(2, "hai ngày cuối tuần"),
    MOT_TUAN(7, "một tuần"),
    HAI_TUAN(14, "hai tuần"),
    MOT_THANG(30, "một tháng");

    private final int soNgay;
    private final String nhan;

    ReadingDeadline(int soNgay, String nhan) {
        this.soNgay = soNgay;
        this.nhan = nhan;
    }

    public int getSoNgay() {
        return soNgay;
    }

    public String getNhan() {
        return nhan;
    }
}
