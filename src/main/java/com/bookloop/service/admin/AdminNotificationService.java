package com.bookloop.service.admin;

import com.bookloop.constant.auth.Role;
import com.bookloop.constant.notification.NotificationLevel;
import com.bookloop.entity.identity.User;
import com.bookloop.entity.identity.Account;
import com.bookloop.repository.identity.AccountRepository;
import com.bookloop.service.notification.NotificationService;
import com.bookloop.service.notification.NotificationService.NotificationContent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Chuyện gì về tài khoản thì báo cho admin, và báo mức nào.
 * Chỉ báo khi đụng tới quyền quản trị:
 *
 *   Sự kiện       | liên quan admin | liên quan Quản lý | vai trò khác
 *   tạo tài khoản | QUAN_TRONG      | THONG_TIN         | không báo
 *   khóa          | NGHIEM_TRONG    | THONG_TIN         | không báo
 *   mở khóa       | QUAN_TRONG      | THONG_TIN         | không báo
 *   thêm vai trò  | QUAN_TRONG      | THONG_TIN         | không báo
 *
 * Thêm vai trò thì xét theo vai trò vừa thêm. Khách hàng với chủ cửa hàng là việc hằng ngày, cần thì xem nhật ký.
 */
@Service
@RequiredArgsConstructor
public class AdminNotificationService {

    private static final String QUAN_TRI_VIEN = Role.QUAN_TRI_VIEN.name();
    private static final String QUAN_LY = Role.QUAN_LY.name();

    private final NotificationService notificationService;
    private final AccountRepository accountRepository;

    @Transactional
    public void accountCreated(Integer maTKThucHien, Account taiKhoan) {

        NotificationLevel mucDo = mucDo(NotificationLevel.QUAN_TRONG, taiKhoan.getVaiTro());
        if (mucDo == null) {
            return;
        }

        gui(maTKThucHien, taiKhoan, "TAO_TAI_KHOAN", mucDo,
                "Tài khoản " + tenVaiTro(taiKhoan.getVaiTro()) + " mới được tạo",
                " đã tạo tài khoản #" + taiKhoan.getMaTK() + " cho " + ten(taiKhoan.getNguoiDung()) + ".");
    }

    @Transactional
    public void accountLocked(Integer maTKThucHien, Account taiKhoan, String lyDo) {

        NotificationLevel mucDo = mucDo(NotificationLevel.NGHIEM_TRONG, taiKhoan.getVaiTro());
        if (mucDo == null) {
            return;
        }

        gui(maTKThucHien, taiKhoan, "KHOA_TAI_KHOAN", mucDo,
                "Tài khoản " + tenVaiTro(taiKhoan.getVaiTro()) + " bị khóa",
                " đã khóa tài khoản #" + taiKhoan.getMaTK() + " của " + ten(taiKhoan.getNguoiDung())
                        + ". Lý do: " + lyDo);
    }

    @Transactional
    public void accountUnlocked(Integer maTKThucHien, Account taiKhoan) {

        NotificationLevel mucDo = mucDo(NotificationLevel.QUAN_TRONG, taiKhoan.getVaiTro());
        if (mucDo == null) {
            return;
        }

        gui(maTKThucHien, taiKhoan, "MO_KHOA_TAI_KHOAN", mucDo,
                "Tài khoản " + tenVaiTro(taiKhoan.getVaiTro()) + " được mở khóa",
                " đã mở khóa tài khoản #" + taiKhoan.getMaTK() + " của " + ten(taiKhoan.getNguoiDung()) + ".");
    }

    // Tài khoản vừa tạo cho vai trò mới của người đã có sẵn
    @Transactional
    public void roleAdded(Integer maTKThucHien, Account taiKhoanMoi) {

        NotificationLevel mucDo = mucDo(NotificationLevel.QUAN_TRONG, taiKhoanMoi.getVaiTro());
        if (mucDo == null) {
            return;
        }

        gui(maTKThucHien, taiKhoanMoi, "THEM_VAI_TRO", mucDo,
                "Thêm vai trò " + tenVaiTro(taiKhoanMoi.getVaiTro()),
                " đã thêm vai trò " + tenVaiTro(taiKhoanMoi.getVaiTro()) + " cho " + ten(taiKhoanMoi.getNguoiDung())
                        + " (tài khoản mới #" + taiKhoanMoi.getMaTK() + ").");
    }

    // null là khỏi báo
    private NotificationLevel mucDo(NotificationLevel khiLienQuanQuanTriVien, String... vaiTroLienQuan) {
        boolean coQuanLy = false;
        for (String vaiTro : vaiTroLienQuan) {
            if (QUAN_TRI_VIEN.equals(vaiTro)) {
                return khiLienQuanQuanTriVien;
            }
            coQuanLy = coQuanLy || QUAN_LY.equals(vaiTro);
        }
        return coQuanLy ? NotificationLevel.THONG_TIN : null;
    }

    private void gui(
            Integer maTKThucHien,
            Account taiKhoan,
            String loai,
            NotificationLevel mucDo,
            String tieuDe,
            String hanhDong
    ) {

        String nguoiThucHien = accountRepository.findById(maTKThucHien)
                .map(thucHien -> ten(thucHien.getNguoiDung()))
                .orElse("Một quản trị viên");

        // Trang tài khoản tự lọc theo ?tuKhoa= nên mở ra là thấy ngay
        String duongDan = "/admin/accounts?tuKhoa="
                + URLEncoder.encode(taiKhoan.getNguoiDung().getEmail(), StandardCharsets.UTF_8);

        notificationService.sendToRole(
                Role.QUAN_TRI_VIEN,
                maTKThucHien,
                new NotificationContent(loai, mucDo, tieuDe, nguoiThucHien + hanhDong, duongDan)
        );
    }

    private static String ten(User nguoiDung) {
        String hoTen = nguoiDung.getHoTen();
        return hoTen == null || hoTen.isBlank() ? nguoiDung.getEmail() : hoTen;
    }

    private static String tenVaiTro(String vaiTro) {
        try {
            return Role.valueOf(vaiTro).getDisplayName();
        } catch (IllegalArgumentException | NullPointerException ex) {
            return String.valueOf(vaiTro);
        }
    }
}
