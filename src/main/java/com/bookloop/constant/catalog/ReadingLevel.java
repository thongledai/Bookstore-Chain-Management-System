package com.bookloop.constant.catalog;

/** Xếp từ dễ đến khó, đừng đổi thứ tự vì lúc chấm điểm có dùng */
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
