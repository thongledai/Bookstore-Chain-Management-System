package com.bookloop.service.notification;

import com.bookloop.dto.notification.NotificationResponse;

import java.util.List;

/** Lưu thông báo xong thì phát ra, chỉ gồm những cái chưa đọc. Việc mình tự làm thì đã đánh dấu đọc sẵn rồi. */
public record NotificationSentEvent(List<BanGhi> thongBaos) {

    public record BanGhi(Integer maTKNhan, NotificationResponse thongBao) {
    }
}
