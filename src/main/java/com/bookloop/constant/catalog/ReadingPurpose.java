package com.bookloop.constant.catalog;

/** Mục đích đọc, một tựa có thể có nhiều nhãn */
public enum ReadingPurpose {
    GIAI_TRI("Giải trí, thư giãn"),
    HOC_TAP("Học tập, thi cử"),
    PHAT_TRIEN("Phát triển bản thân"),
    CONG_VIEC("Phục vụ công việc"),
    QUA_TANG("Làm quà tặng");

    private final String nhan;

    ReadingPurpose(String nhan) {
        this.nhan = nhan;
    }

    public String getNhan() {
        return nhan;
    }
}
