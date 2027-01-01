package com.bookloop.service.membership;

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
public class MembershipNotifier {

    public static final String TRANG_HOI_VIEN = "/hoi-vien";
    private static final String TRANG_QUAN_LY = "/management/membership";

    private final NotificationService notificationService;
    private final AccountRepository accountRepository;

    public void toMember(Integer maND, String loai, String tieuDe, String noiDung, String duongDan) {
        send(maND, Role.KHACH_HANG, loai, tieuDe, noiDung, duongDan);
    }

    public void toShopOwner(Integer maND, String tieuDe, String noiDung) {
        send(maND, Role.CHU_CUA_HANG, "HOI_VIEN_GIU_SACH", tieuDe, noiDung, "/store/books");
    }

    public void toShopOwner(Integer maND, String loai, String tieuDe, String noiDung, String duongDan) {
        send(maND, Role.CHU_CUA_HANG, loai, tieuDe, noiDung, duongDan);
    }

    public void toManagers(String loai, String tieuDe, String noiDung) {
        notificationService.sendToRole(Role.QUAN_LY, null, new NotificationContent(
                loai, NotificationLevel.THONG_TIN, tieuDe, noiDung, TRANG_QUAN_LY));
    }

    private void send(Integer maND, Role vaiTro, String loai, String tieuDe, String noiDung, String duongDan) {
        accountRepository.findByNguoiDung_MaNDAndVaiTro(maND, vaiTro.name())
                .filter(taiKhoan -> AccountStatus.HOAT_DONG.name().equals(taiKhoan.getTrangThai()))
                .ifPresent(taiKhoan -> notificationService.sendToAccount(taiKhoan, new NotificationContent(
                        loai, NotificationLevel.THONG_TIN, tieuDe, noiDung, duongDan)));
    }
}
