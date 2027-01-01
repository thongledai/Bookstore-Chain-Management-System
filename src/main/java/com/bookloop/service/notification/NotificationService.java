package com.bookloop.service.notification;

import com.bookloop.constant.auth.AccountStatus;
import com.bookloop.constant.auth.Role;
import com.bookloop.constant.notification.NotificationLevel;
import com.bookloop.dto.catalog.PageResponse;
import com.bookloop.dto.notification.NotificationResponse;
import com.bookloop.entity.identity.Account;
import com.bookloop.entity.notification.Notification;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.notification.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** Chỉ lưu và đọc thông báo. Báo cho ai, báo gì thì từng phần tự quyết (ví dụ AdminNotificationService). */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final int TIEU_DE_MAX = 255;
    private static final int NOI_DUNG_MAX = 1000;

    private final NotificationRepository notificationRepository;
    private final ApplicationEventPublisher eventPublisher;

    public record NotificationContent(
            String loai,
            NotificationLevel mucDo,
            String tieuDe,
            String noiDung,
            String duongDan
    ) {
    }

    /**
     * Gửi cho mọi tài khoản của một vai trò. Người vừa làm việc đó cũng có một bản để xem lại,
     * nhưng đánh dấu đọc sẵn vì họ biết rồi.
     */
    @Transactional
    public void sendToRole(Role vaiTroNhan, Integer maTKThucHien, NotificationContent noiDung) {

        List<Account> nguoiNhan = notificationRepository.findAccountsByRoleAndStatus(
                vaiTroNhan.name(),
                AccountStatus.HOAT_DONG.name()
        );

        persist(nguoiNhan, maTKThucHien, noiDung);
    }

    /** Gửi cho đúng một tài khoản */
    @Transactional
    public void sendToAccount(Account taiKhoanNhan, NotificationContent noiDung) {
        persist(List.of(taiKhoanNhan), null, noiDung);
    }

    private void persist(List<Account> nguoiNhan, Integer maTKThucHien, NotificationContent noiDung) {

        LocalDateTime now = LocalDateTime.now();

        List<Notification> thongBaos = nguoiNhan.stream()
                .map(taiKhoan -> {
                    boolean laNguoiThucHien = taiKhoan.getMaTK().equals(maTKThucHien);
                    return Notification.builder()
                            .taiKhoanNhan(taiKhoan)
                            .loai(noiDung.loai())
                            .mucDo(noiDung.mucDo().name())
                            .tieuDe(cut(noiDung.tieuDe(), TIEU_DE_MAX))
                            .noiDung(cut(noiDung.noiDung(), NOI_DUNG_MAX))
                            .duongDan(noiDung.duongDan())
                            .daDoc(laNguoiThucHien)
                            .ngayDoc(laNguoiThucHien ? now : null)
                            .ngayTao(now)
                            .build();
                })
                .toList();

        List<Notification> daLuu = notificationRepository.saveAll(thongBaos);

        // NotificationPusher nghe cái này sau khi lưu xong
        eventPublisher.publishEvent(new NotificationSentEvent(
                daLuu.stream()
                        .filter(thongBao -> !thongBao.isDaDoc())
                        .map(thongBao -> new NotificationSentEvent.BanGhi(
                                thongBao.getTaiKhoanNhan().getMaTK(),
                                NotificationResponse.from(thongBao)
                        ))
                        .toList()
        ));
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> danhSach(Integer maTK, int page, int size) {

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

        return PageResponse.of(
                notificationRepository
                        .findByTaiKhoanNhan_MaTKOrderByNgayTaoDescMaThongBaoDesc(
                                maTK,
                                PageRequest.of(safePage, safeSize)
                        )
                        .map(NotificationResponse::from)
        );
    }

    @Transactional(readOnly = true)
    public long countUnread(Integer maTK) {
        return notificationRepository.countByTaiKhoanNhan_MaTKAndDaDocFalse(maTK);
    }

    @Transactional
    public void markRead(Integer maTK, Integer maThongBao) {

        Notification thongBao = notificationRepository
                .findByMaThongBaoAndTaiKhoanNhan_MaTK(maThongBao, maTK)
                .orElseThrow(() -> new BusinessException("Thông báo không tồn tại"));

        if (!thongBao.isDaDoc()) {
            thongBao.setDaDoc(true);
            thongBao.setNgayDoc(LocalDateTime.now());
            notificationRepository.save(thongBao);
        }
    }

    @Transactional
    public void markAllAsRead(Integer maTK) {
        notificationRepository.markAllRead(maTK, LocalDateTime.now());
    }

    private static String cut(String value, int max) {
        if (value == null || value.length() <= max) {
            return value;
        }
        return value.substring(0, max - 1) + "…";
    }
}
