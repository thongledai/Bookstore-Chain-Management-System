package com.bookloop.constant.catalog;

/** Nhãn độ khó của tựa sách, xếp từ dễ đến khó: thứ tự khai báo được dùng khi chấm điểm. */
public enum ReadingLevel {
    CO_BAN("Dễ đọc, cho người mới"),
    TRUNG_BINH("Cần quen chủ đề một chút"),
    CHUYEN_SAU("Chuyên sâu");

    private final String nhan;

    ReadingLevel(String nhan) {
        this.nhan = nhan;
    }

    public String getNhan() {
        return nhan;
    }
}
