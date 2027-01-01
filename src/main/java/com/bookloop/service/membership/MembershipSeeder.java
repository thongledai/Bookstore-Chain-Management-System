package com.bookloop.service.membership;

import com.bookloop.entity.membership.GiftMilestone;
import com.bookloop.entity.membership.MembershipPlan;
import com.bookloop.repository.membership.GiftMilestoneRepository;
import com.bookloop.repository.membership.MembershipPlanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Component
@RequiredArgsConstructor
public class MembershipSeeder implements ApplicationRunner {

    private final MembershipPlanRepository planRepository;
    private final GiftMilestoneRepository milestoneRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (planRepository.count() == 0) {
            planRepository.saveAll(List.of(plan("Gói tháng", 1, 99_000), plan("Gói năm", 12, 990_000)));
        }
        if (milestoneRepository.count() == 0) {
            milestoneRepository.saveAll(List.of(10, 25, 50, 100).stream()
                    .map(soCuon -> GiftMilestone.builder().soCuon(soCuon).soLuongTon(0).dangDung(true).build())
                    .toList());
        }
    }

    private static MembershipPlan plan(String ten, int soThang, long gia) {
        return MembershipPlan.builder().ten(ten).soThang(soThang).gia(BigDecimal.valueOf(gia)).dangBan(true).build();
    }
}
