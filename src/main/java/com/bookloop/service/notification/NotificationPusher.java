package com.bookloop.service.notification;

import com.bookloop.repository.notification.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

/** Có thông báo mới thì đẩy qua WebSocket. Lưu xong mới đẩy nên không báo nhầm cái bị rollback. */
@Component
@RequiredArgsConstructor
public class NotificationPusher {

    public static final String LOAI_TIN_THAY_DOI = "DU_LIEU_THAY_DOI";

    private static final Logger log = LoggerFactory.getLogger(NotificationPusher.class);

    private final NotificationSocketHandler socketHandler;
    private final NotificationRepository notificationRepository;
    private final ObjectMapper objectMapper;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void day(NotificationSentEvent event) {
        for (NotificationSentEvent.BanGhi banGhi : event.thongBaos()) {
            Integer maTK = banGhi.maTKNhan();

            // Không mở trang thì khỏi báo, lần sau vào sẽ thấy
            if (!socketHandler.isConnected(maTK)) {
                continue;
            }

            try {
                long chuaDoc = notificationRepository.countByTaiKhoanNhan_MaTKAndDaDocFalse(maTK);
                socketHandler.gui(maTK, objectMapper.writeValueAsString(Map.of(
                        "type", "THONG_BAO_MOI",
                        "thongBao", banGhi.thongBao(),
                        "chuaDoc", chuaDoc
                )));
                // Báo thêm loại thông báo để trang nào liên quan thì tự tải lại
                socketHandler.gui(maTK, objectMapper.writeValueAsString(Map.of(
                        "type", LOAI_TIN_THAY_DOI,
                        "loai", String.valueOf(banGhi.thongBao().loai())
                )));
            } catch (RuntimeException ex) {
                // Báo không được thì thôi, đừng làm hỏng việc chính
                log.warn("Không đẩy được thông báo #{}: {}", banGhi.thongBao().maThongBao(), ex.getMessage());
            }
        }
    }
}
