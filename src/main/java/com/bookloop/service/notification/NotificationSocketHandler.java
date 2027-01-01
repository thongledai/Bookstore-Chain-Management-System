package com.bookloop.service.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Giữ các kết nối WebSocket theo tài khoản và đẩy tin xuống.
 * Chỉ có server gửi, trình duyệt chỉ gửi tin giữ kết nối nên bỏ qua. Lưu trong RAM, chạy một máy thì đủ.
 */
@Component
public class NotificationSocketHandler extends TextWebSocketHandler {

    // Lúc bắt tay kiểm vé xong thì gắn vào đây
    public static final String THUOC_TINH_MA_TK = "maTK";

    // Mỗi tab là một kết nối, nhiều quá thì chặn bớt
    private static final int TOI_DA_MOI_TAI_KHOAN = 5;
    private static final int THOI_GIAN_GUI_TOI_DA_MS = 5_000;
    private static final int BO_DEM_TOI_DA_BYTES = 64 * 1024;

    private static final Logger log = LoggerFactory.getLogger(NotificationSocketHandler.class);

    private final Map<Integer, Map<String, WebSocketSession>> phienTheoTaiKhoan = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        Integer maTK = maTK(session);
        if (maTK == null) {
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }

        Map<String, WebSocketSession> phien =
                phienTheoTaiKhoan.computeIfAbsent(maTK, key -> new ConcurrentHashMap<>());

        if (phien.size() >= TOI_DA_MOI_TAI_KHOAN) {
            session.close(CloseStatus.POLICY_VIOLATION.withReason("Quá nhiều kết nối"));
            return;
        }

        // Nhiều luồng có thể gửi cùng lúc, lớp này xếp hàng giùm
        phien.put(session.getId(),
                new ConcurrentWebSocketSessionDecorator(session, THOI_GIAN_GUI_TOI_DA_MS, BO_DEM_TOI_DA_BYTES));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Integer maTK = maTK(session);
        if (maTK == null) {
            return;
        }
        phienTheoTaiKhoan.computeIfPresent(maTK, (key, phien) -> {
            phien.remove(session.getId());
            return phien.isEmpty() ? null : phien;
        });
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        // Tin giữ kết nối, khỏi trả lời
    }

    public boolean isConnected(Integer maTK) {
        return phienTheoTaiKhoan.containsKey(maTK);
    }

    public void gui(Integer maTK, String noiDung) {
        Map<String, WebSocketSession> phien = phienTheoTaiKhoan.get(maTK);
        if (phien == null) {
            return;
        }

        TextMessage message = new TextMessage(noiDung);
        for (WebSocketSession session : phien.values()) {
            try {
                if (session.isOpen()) {
                    session.sendMessage(message);
                }
            } catch (Exception ex) {
                // Kết nối hỏng thì bỏ, tải lại trang là thấy thông báo
                log.debug("Không đẩy được thông báo cho tài khoản {}: {}", maTK, ex.getMessage());
                try {
                    session.close(CloseStatus.SERVER_ERROR);
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static Integer maTK(WebSocketSession session) {
        Object value = session.getAttributes().get(THUOC_TINH_MA_TK);
        return value instanceof Integer maTK ? maTK : null;
    }
}
