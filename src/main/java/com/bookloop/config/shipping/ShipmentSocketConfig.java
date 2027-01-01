package com.bookloop.config.shipping;

import com.bookloop.service.notification.NotificationTicketService;
import com.bookloop.repository.identity.AccountRepository;
import com.bookloop.entity.shipping.ShippingCarrier;
import com.bookloop.service.notification.ShipmentSocketHandler;
import com.bookloop.service.shipping.ShippingCarrierResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Map;
import java.util.Optional;

/**
 * Đăng ký kênh WebSocket /ws/shipping?ticket=... cho cổng đơn vị vận chuyển.
 * Vé lấy từ POST /api/notifications/ticket như kênh thông báo; hãng được xác định theo tài khoản của vé.
 */
@Configuration
@RequiredArgsConstructor
public class ShipmentSocketConfig implements WebSocketConfigurer {

    private final ShipmentSocketHandler handler;
    private final ShippingCarrierResolver shippingCarrierResolver;
    private final NotificationTicketService ticketService;
    private final AccountRepository accountRepository;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/ws/shipping")
                .setAllowedOriginPatterns("*")
                .addInterceptors(new MaCodeHandshakeInterceptor());
    }

    private final class MaCodeHandshakeInterceptor implements HandshakeInterceptor {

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

            Optional<ShippingCarrier> donVi = accountRepository.findMaCodeVanChuyen(maTK.get())
                    .flatMap(shippingCarrierResolver::find);
            if (donVi.isEmpty()) {
                response.setStatusCode(HttpStatus.FORBIDDEN);
                return false;
            }
            if (!ShippingCarrierResolver.isActive(donVi.get())) {
                response.setStatusCode(HttpStatus.FORBIDDEN);
                return false;
            }

            attributes.put(ShipmentSocketHandler.THUOC_TINH_MA_CODE, donVi.get().getMaCode());
            return true;
        }

        @Override
        public void afterHandshake(
                ServerHttpRequest request,
                ServerHttpResponse response,
                WebSocketHandler wsHandler,
                Exception exception
        ) {
            // không cần làm gì
        }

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
