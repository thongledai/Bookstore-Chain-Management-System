package com.bookloop.service.notification;

import com.bookloop.service.order.CarrierChangedEvent;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

/** Báo cho trang của hãng biết đơn vừa đổi (/ws/shipping). Chỉ báo thôi, trang tự gọi API lấy danh sách mới. */
@Component
@RequiredArgsConstructor
public class CarrierChangedPusher {

    public static final String LOAI_TIN = "VAN_CHUYEN_THAY_DOI";

    private static final Logger log = LoggerFactory.getLogger(CarrierChangedPusher.class);

    private final ShipmentSocketHandler socketHandler;
    private final ObjectMapper objectMapper;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void push(CarrierChangedEvent event) {
        if (!socketHandler.isConnected(event.maCode())) {
            return;
        }

        try {
            socketHandler.gui(event.maCode(), objectMapper.writeValueAsString(Map.of("type", LOAI_TIN)));
        } catch (RuntimeException ex) {
            // Báo không được thì thôi, đừng làm hỏng việc chính
            log.warn("Không đẩy được cập nhật cho hãng {}: {}", event.maCode(), ex.getMessage());
        }
    }
}
