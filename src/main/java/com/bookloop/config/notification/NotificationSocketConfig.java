package com.bookloop.config.notification;

import com.bookloop.service.notification.NotificationSocketHandler;
import com.bookloop.service.notification.NotificationTicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Map;
import java.util.Optional;

/** Mở kênh /ws/notifications. Lúc bắt tay phải có vé lấy từ POST /api/thong-bao/ticket. */
@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class NotificationSocketConfig implements WebSocketConfigurer {

    private final NotificationSocketHandler handler;
    private final NotificationTicketService ticketService;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/ws/notifications")
                // Tự so tên miền ở dưới chứ không dùng cấu hình có sẵn, vì chạy sau proxy của hosting
                // thì http/https của request không còn giống bên trình duyệt
                .setAllowedOriginPatterns("*")
                .addInterceptors(new TicketHandshakeInterceptor());
    }

    private final class TicketHandshakeInterceptor implements HandshakeInterceptor {

        @Override
        public boolean beforeHandshake(
                ServerHttpRequest request,
                ServerHttpResponse response,
                WebSocketHandler wsHandler,
                Map<String, Object> attributes
        ) {
            if (!isSameHost(request)) {
                response.setStatusCode(HttpStatus.FORBIDDEN);
                return false;
            }

            String ticket = UriComponentsBuilder.fromUri(request.getURI())
                    .build()
                    .getQueryParams()
                    .getFirst("ticket");

            Optional<Integer> maTK = ticketService.consume(ticket);
            if (maTK.isEmpty()) {
                response.setStatusCode(HttpStatus.UNAUTHORIZED);
                return false;
            }

            attributes.put(NotificationSocketHandler.THUOC_TINH_MA_TK, maTK.get());
            return true;
        }

        @Override
        public void afterHandshake(
                ServerHttpRequest request,
                ServerHttpResponse response,
                WebSocketHandler wsHandler,
                Exception exception
        ) {
        }

        // Chỉ nhận socket mở từ chính trang của mình. Gọi từ Postman hay script thì không có Origin.
        private boolean isSameHost(ServerHttpRequest request) {
            String origin = request.getHeaders().getOrigin();
            if (origin == null) {
                return true;
            }

            String host = request.getHeaders().getFirst("X-Forwarded-Host");
            if (host == null || host.isBlank()) {
                host = request.getHeaders().getFirst(HttpHeaders.HOST);
            }

            try {
                URI uri = URI.create(origin);
                String originHost = uri.getPort() == -1 ? uri.getHost() : uri.getHost() + ":" + uri.getPort();
                return originHost != null && originHost.equalsIgnoreCase(host);
            } catch (IllegalArgumentException ex) {
                return false;
            }
        }
    }
}
