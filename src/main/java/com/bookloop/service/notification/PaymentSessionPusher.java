package com.bookloop.service.notification;

import com.bookloop.service.payment.PaymentSessionChangedEvent;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

/** Báo cho trang quét mã biết phiên vừa đổi trạng thái. Trang tự gọi API lấy chi tiết. Lưu xong mới báo. */
@Component
@RequiredArgsConstructor
public class PaymentSessionPusher {

    public static final String LOAI_TIN = "PHIEN_THANH_TOAN_DOI";

    private static final Logger log = LoggerFactory.getLogger(PaymentSessionPusher.class);

    private final NotificationSocketHandler socketHandler;
    private final ObjectMapper objectMapper;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void push(PaymentSessionChangedEvent event) {
        if (!socketHandler.isConnected(event.maTK())) {
            return;
        }

        try {
            socketHandler.gui(event.maTK(), objectMapper.writeValueAsString(Map.of(
                    "type", LOAI_TIN,
                    "maPhien", event.maPhien(),
                    "trangThai", event.trangThai()
            )));
        } catch (RuntimeException ex) {
            // Báo không được thì thôi, đừng làm hỏng việc chính
            log.warn("Không đẩy được trạng thái phiên thanh toán #{}: {}", event.maPhien(), ex.getMessage());
        }
    }
}
