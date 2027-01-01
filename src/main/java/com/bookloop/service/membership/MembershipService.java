package com.bookloop.service.membership;

import com.bookloop.entity.membership.MembershipPeriod;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.membership.MembershipPeriodRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MembershipService {

    private static final DateTimeFormatter NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final MembershipPeriodRepository periodRepository;
    private final MemberProfileStore profileStore;
    private final MemberBenefitService benefitService;
    private final MembershipNotifier notifier;

    public record Purchase(String tenGoi, Integer soThang, BigDecimal gia) {
    }

    @Transactional(readOnly = true)
    public Optional<LocalDateTime> activeUntil(Integer maND) {
        if (periodRepository.findActive(maND, LocalDateTime.now()).isEmpty()) {
            return Optional.empty();
        }
        return periodRepository.findFirstByMaNDOrderByKetThucDesc(maND).map(MembershipPeriod::getKetThuc);
    }

    @Transactional(readOnly = true)
    public void requireActive(Integer maND) {
        if (activeUntil(maND).isEmpty()) {
            throw new BusinessException("Quyền lợi này dành cho hội viên đang còn hạn");
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void activate(Integer maND, Purchase goi, Integer maPhien, String maGiaoDichCong) {
        profileStore.lock(maND);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime ketThucCu = periodRepository.findFirstByMaNDOrderByKetThucDesc(maND)
                .map(MembershipPeriod::getKetThuc).orElse(null);
        LocalDateTime batDau = MembershipRules.periodStart(now, ketThucCu);
        MembershipPeriod ky = periodRepository.saveAndFlush(MembershipPeriod.builder()
                .maND(maND)
                .tenGoi(goi.tenGoi())
                .soThang(goi.soThang())
                .gia(goi.gia())
                .batDau(batDau)
                .ketThuc(batDau.plusMonths(goi.soThang()))
                .maPhien(maPhien)
                .maGiaoDichCong(maGiaoDichCong)
                .ngayTao(now)
                .build());
        benefitService.issue(maND);
        boolean giaHan = batDau.equals(ketThucCu);
        notifier.toMember(maND, "HOI_VIEN_KICH_HOAT",
                giaHan ? "Đã gia hạn hội viên" : "Bạn đã là hội viên BookLoop",
                "Hội viên của bạn có hạn đến " + ky.getKetThuc().format(NGAY) + ".", MembershipNotifier.TRANG_HOI_VIEN);
    }
}
