package com.bookloop.constant.notification;

public enum NotificationLevel {

    // Xử lý ngay
    NGHIEM_TRONG("Nghiêm trọng"),

    // Nên xem sớm
    QUAN_TRONG("Quan trọng"),

    // Biết vậy thôi
    THONG_TIN("Thông tin");

    private final String tenHienThi;

    NotificationLevel(String tenHienThi) {
        this.tenHienThi = tenHienThi;
    }

    public String getDisplayName() {
        return tenHienThi;
    }
}
