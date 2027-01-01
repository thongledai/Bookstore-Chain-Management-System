package com.bookloop.service.notification;

import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Vé một lần để mở WebSocket.
 *
 * Lúc mở socket trình duyệt không gắn được header, mà để JWT trên URL thì lộ trong log.
 * Nên phải xin vé qua REST trước rồi mở socket kèm vé. Vé sống vài chục giây, dùng xong là hủy.
 */
@Service
public class NotificationTicketService {

    static final Duration THOI_HAN = Duration.ofSeconds(30);

    private final SecureRandom random = new SecureRandom();
    private final Map<String, Ve> veDangCho = new ConcurrentHashMap<>();
    private final Clock clock;

    public NotificationTicketService() {
        this(Clock.systemUTC());
    }

    NotificationTicketService(Clock clock) {
        this.clock = clock;
    }

    public String issue(Integer maTK) {
        Instant now = clock.instant();

        // Vé không ai dùng thì dọn luôn ở đây
        veDangCho.values().removeIf(ve -> !ve.hetHan().isAfter(now));

        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String ma = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        veDangCho.put(ma, new Ve(maTK, now.plus(THOI_HAN)));
        return ma;
    }

    /** Trả về tài khoản nếu vé còn hạn. Đúng hay sai thì vé cũng hết dùng. */
    public Optional<Integer> consume(String ma) {
        if (ma == null || ma.isBlank()) {
            return Optional.empty();
        }

        Ve ve = veDangCho.remove(ma);
        if (ve == null || !ve.hetHan().isAfter(clock.instant())) {
            return Optional.empty();
        }
        return Optional.of(ve.maTK());
    }

    private record Ve(Integer maTK, Instant hetHan) {
    }
}
