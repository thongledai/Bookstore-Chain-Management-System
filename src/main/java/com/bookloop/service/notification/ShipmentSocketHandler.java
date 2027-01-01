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
 * Giữ kết nối WebSocket của các hãng vận chuyển.
 * Một hãng có thể có nhiều tài khoản nên gom theo mã hãng, lấy từ tài khoản của vé. Cũng lưu trong RAM.
 */
@Component
public class ShipmentSocketHandler extends TextWebSocketHandler {

    // Lúc bắt tay kiểm mã hãng xong thì gắn vào đây
    public static final String THUOC_TINH_MA_CODE = "maCode";

    private static final int TOI_DA_MOI_HANG = 20;
    private static final int THOI_GIAN_GUI_TOI_DA_MS = 5_000;
    private static final int BO_DEM_TOI_DA_BYTES = 64 * 1024;

    private static final Logger log = LoggerFactory.getLogger(ShipmentSocketHandler.class);

    private final Map<String, Map<String, WebSocketSession>> phienTheoHang = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String maCode = maCode(session);
        if (maCode == null) {
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }

        Map<String, WebSocketSession> phien =
                phienTheoHang.computeIfAbsent(maCode, key -> new ConcurrentHashMap<>());

        if (phien.size() >= TOI_DA_MOI_HANG) {
            session.close(CloseStatus.POLICY_VIOLATION.withReason("Quá nhiều kết nối"));
            return;
        }

        phien.put(session.getId(),
                new ConcurrentWebSocketSessionDecorator(session, THOI_GIAN_GUI_TOI_DA_MS, BO_DEM_TOI_DA_BYTES));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String maCode = maCode(session);
        if (maCode == null) {
            return;
        }
        phienTheoHang.computeIfPresent(maCode, (key, phien) -> {
            phien.remove(session.getId());
            return phien.isEmpty() ? null : phien;
        });
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        // Tin giữ kết nối, khỏi trả lời
    }

    public boolean isConnected(String maCode) {
        return phienTheoHang.containsKey(maCode);
    }

    public void gui(String maCode, String noiDung) {
        Map<String, WebSocketSession> phien = phienTheoHang.get(maCode);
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
                // Kết nối hỏng thì bỏ, nối lại hoặc tải lại trang là có
                log.debug("Không đẩy được tin cho hãng {}: {}", maCode, ex.getMessage());
                try {
                    session.close(CloseStatus.SERVER_ERROR);
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static String maCode(WebSocketSession session) {
        Object value = session.getAttributes().get(THUOC_TINH_MA_CODE);
        return value instanceof String maCode ? maCode : null;
    }
}
