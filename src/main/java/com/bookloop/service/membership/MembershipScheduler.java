package com.bookloop.service.membership;

import com.bookloop.repository.membership.MembershipPeriodRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class MembershipScheduler {

    private static final Logger log = LoggerFactory.getLogger(MembershipScheduler.class);

    private final MembershipPeriodRepository periodRepository;
    private final MemberBenefitService benefitService;
    private final MemberGiftService giftService;
    private final BookHoldService holdService;

    @Scheduled(
            fixedDelayString = "${marketplace.membership.sync-interval-ms:1800000}",
            initialDelayString = "${marketplace.membership.sync-initial-delay-ms:90000}"
    )
    public void syncMembers() {
        for (Integer maND : periodRepository.findActiveMemberIds(LocalDateTime.now())) {
            try {
                benefitService.issue(maND);
                giftService.sync(maND);
            } catch (RuntimeException ex) {
                log.warn("Chưa cập nhật được quyền lợi hội viên {}: {}", maND, ex.getMessage());
            }
        }
    }

    @Scheduled(fixedDelayString = "${marketplace.membership.hold-interval-ms:30000}")
    public void refreshHolds() {
        for (Integer maSach : holdService.booksToRefresh()) {
            try {
                holdService.refresh(maSach);
            } catch (RuntimeException ex) {
                log.warn("Chưa cập nhật được sách đang giữ {}: {}", maSach, ex.getMessage());
            }
        }
    }
}
