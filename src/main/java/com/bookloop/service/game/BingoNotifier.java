package com.bookloop.service.game;

import com.bookloop.constant.auth.AccountStatus;
import com.bookloop.constant.auth.Role;
import com.bookloop.constant.notification.NotificationLevel;
import com.bookloop.repository.identity.AccountRepository;
import com.bookloop.service.notification.NotificationService;
import com.bookloop.service.notification.NotificationService.NotificationContent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BingoNotifier {

    private static final String TRANG_BINGO = "/bingo";

    private final NotificationService notificationService;
    private final AccountRepository accountRepository;

    public void send(Integer maND, String loai, String tieuDe, String noiDung) {
        accountRepository.findByNguoiDung_MaNDAndVaiTro(maND, Role.KHACH_HANG.name())
                .filter(taiKhoan -> AccountStatus.HOAT_DONG.name().equals(taiKhoan.getTrangThai()))
                .ifPresent(taiKhoan -> notificationService.sendToAccount(taiKhoan, new NotificationContent(
                        loai, NotificationLevel.THONG_TIN, tieuDe, noiDung, TRANG_BINGO)));
    }
}
