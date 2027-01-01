package com.bookloop.service.management;

import java.util.List;
import com.bookloop.constant.auth.AccountStatus;
import com.bookloop.constant.auth.Role;
import com.bookloop.entity.identity.Account;
import com.bookloop.repository.notification.NotificationRepository;
import com.bookloop.service.notification.NotificationSocketHandler;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

/**
 * Báo VAN_HANH_THAY_DOI qua WebSocket để trang Quản lý tự cập nhật. Chỉ báo chứ không lưu thông báo, và lưu xong dữ
 * liệu mới báo.
 */
@Component
@RequiredArgsConstructor
public class OperationsPusher {

    public static final String LOAI_TIN = "VAN_HANH_THAY_DOI";

    private static final Logger log = LoggerFactory.getLogger(OperationsPusher.class);

    private final NotificationSocketHandler socketHandler;
    private final NotificationRepository notificationRepository;
    private final ObjectMapper objectMapper;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void push(OperationsChangedEvent event) {
        try {
            String tin = objectMapper.writeValueAsString(Map.of("type", LOAI_TIN, "phan", event.phan()));
            for (Role vaiTro : List.of(Role.QUAN_LY, Role.QUAN_TRI_VIEN)) {
                for (Account taiKhoan : notificationRepository.findAccountsByRoleAndStatus(
                        vaiTro.name(), AccountStatus.HOAT_DONG.name())) {
                    if (socketHandler.isConnected(taiKhoan.getMaTK())) {
                        socketHandler.gui(taiKhoan.getMaTK(), tin);
                    }
                }
            }
        } catch (RuntimeException ex) {
            // Báo không được thì thôi, đừng làm hỏng việc chính
            log.warn("Không đẩy được thay đổi vận hành {}: {}", event.phan(), ex.getMessage());
        }
    }
}
