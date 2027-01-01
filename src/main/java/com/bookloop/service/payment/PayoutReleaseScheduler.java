package com.bookloop.service.payment;

import com.bookloop.repository.payment.TransferRequestRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/** Định kỳ tìm các khoản chi đã hết thời gian tạm giữ và chuyển sang chờ Quản lý chuyển khoản. */
@Slf4j
@Component
@RequiredArgsConstructor
public class PayoutReleaseScheduler {

    private final TransferRequestRepository transferRequestRepository;
    private final PayoutReleaseService payoutReleaseService;

    @Scheduled(
            fixedDelayString = "${marketplace.payout.release-interval-ms:300000}",
            initialDelayString = "${marketplace.payout.release-initial-delay-ms:30000}"
    )
    public void releaseExpiredHolds() {
        for (Integer maDHCH : transferRequestRepository.timDonHetHanGiu(LocalDateTime.now())) {
            try {
                payoutReleaseService.release(maDHCH);
            } catch (RuntimeException ex) {
                log.warn("Chưa nhả được khoản chi của đơn #{}: {}", maDHCH, ex.getMessage());
            }
        }
    }
}
