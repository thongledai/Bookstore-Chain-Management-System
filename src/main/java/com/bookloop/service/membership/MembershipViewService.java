package com.bookloop.service.membership;

import com.bookloop.config.payment.PaymentProperties;
import com.bookloop.constant.membership.GiftSource;
import com.bookloop.constant.membership.GiftStatus;
import com.bookloop.constant.order.OrderStatus;
import com.bookloop.dto.membership.MembershipPlansResponse;
import com.bookloop.dto.membership.MembershipStateResponse;
import com.bookloop.entity.membership.GiftMilestone;
import com.bookloop.entity.membership.MemberBenefit;
import com.bookloop.entity.membership.MemberGift;
import com.bookloop.entity.membership.MemberProfile;
import com.bookloop.entity.membership.MembershipPeriod;
import com.bookloop.entity.membership.MembershipPlan;
import com.bookloop.entity.payment.Promotion;
import com.bookloop.repository.membership.GiftMilestoneRepository;
import com.bookloop.repository.membership.MemberGiftRepository;
import com.bookloop.repository.membership.MemberProfileRepository;
import com.bookloop.repository.membership.MembershipPeriodRepository;
import com.bookloop.repository.membership.MembershipPlanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MembershipViewService {

    private final MembershipPlanRepository planRepository;
    private final MembershipPeriodRepository periodRepository;
    private final MemberProfileRepository profileRepository;
    private final GiftMilestoneRepository milestoneRepository;
    private final MemberGiftRepository giftRepository;
    private final MemberBenefitService benefitService;
    private final MembershipService membershipService;
    private final BookHoldService holdService;
    private final PaymentProperties paymentProperties;

    @Transactional(readOnly = true)
    public MembershipPlansResponse plans() {
        return new MembershipPlansResponse(
                paymentProperties.isEnabled(),
                planRepository.findAllByOrderBySoThangAsc().stream()
                        .filter(MembershipPlan::isDangBan)
                        .map(g -> new MembershipPlansResponse.Plan(g.getMaGoi(), g.getTen(), g.getSoThang(), g.getGia()))
                        .toList(),
                milestoneRepository.findAllByOrderBySoCuonAsc().stream()
                        .filter(GiftMilestone::isDangDung)
                        .map(GiftMilestone::getSoCuon)
                        .toList());
    }

    @Transactional(readOnly = true)
    public MembershipStateResponse state(Integer maND) {
        LocalDateTime ketThuc = membershipService.activeUntil(maND).orElse(null);
        LocalDateTime hanCu = periodRepository.findFirstByMaNDOrderByKetThucDesc(maND)
                .map(MembershipPeriod::getKetThuc).orElse(null);
        LocalDateTime batDau = ketThuc == null ? null
                : periodRepository.findActive(maND, LocalDateTime.now()).map(MembershipPeriod::getBatDau).orElse(null);
        List<MemberGift> quaTang = giftRepository.findAllByNguoiNhan_MaNDOrderByMaQuaAsc(maND);
        return new MembershipStateResponse(
                ketThuc != null, batDau, hanCu,
                benefitService.current(maND).map(MembershipViewService::benefit).orElse(null),
                birthday(maND, quaTang),
                periodRepository.countBooks(maND, OrderStatus.DA_GIAO.name()),
                milestones(quaTang),
                holdService.list(maND));
    }

    private static MembershipStateResponse.Benefit benefit(MemberBenefit q) {
        return new MembershipStateResponse.Benefit(q.getBatDau(), q.getKetThuc(), voucher(q.getFreeship()), voucher(q.getVoucher()));
    }

    private static MembershipStateResponse.Voucher voucher(Promotion p) {
        return new MembershipStateResponse.Voucher(p.getCode(), p.getSoLuong(), Math.max(0, p.getSoLuong() - p.getDaSuDung()));
    }

    private MembershipStateResponse.Birthday birthday(Integer maND, List<MemberGift> quaTang) {
        LocalDate homNay = LocalDate.now();
        LocalDate ngaySinh = profileRepository.findById(maND).map(MemberProfile::getNgaySinh).orElse(null);
        MemberGift namNay = quaTang.stream()
                .filter(g -> MemberGiftService.birthdayKey(homNay.getYear()).equals(g.getKhoa()))
                .findFirst().orElse(null);
        return new MembershipStateResponse.Birthday(
                ngaySinh,
                quaTang.stream().noneMatch(g -> g.getNguon() == GiftSource.SINH_NHAT),
                ngaySinh != null && ngaySinh.getMonthValue() == homNay.getMonthValue(),
                namNay == null ? null : namNay.getTenQua(),
                namNay == null ? null : namNay.getTrangThai().name(),
                namNay == null ? null : namNay.getMaVanDon());
    }

    private List<MembershipStateResponse.Milestone> milestones(List<MemberGift> quaTang) {
        Map<Integer, MemberGift> byMoc = quaTang.stream()
                .filter(g -> g.getNguon() == GiftSource.MOC)
                .collect(Collectors.toMap(MemberGift::getMaMoc, Function.identity()));
        return milestoneRepository.findAllByOrderBySoCuonAsc().stream()
                .filter(m -> m.isDangDung() || byMoc.containsKey(m.getMaMoc()))
                .map(m -> milestone(m, byMoc.get(m.getMaMoc())))
                .sorted(Comparator.comparing(MembershipStateResponse.Milestone::soCuon))
                .toList();
    }

    private static MembershipStateResponse.Milestone milestone(GiftMilestone moc, MemberGift qua) {
        if (qua == null || qua.getTrangThai() == GiftStatus.DA_THU_HOI) {
            return new MembershipStateResponse.Milestone(
                    qua == null ? moc.getSoCuon() : qua.getSoCuon(), null, null, null, null, null, null, null);
        }
        boolean daNhan = qua.getTrangThai() == GiftStatus.DA_GIAO;
        return new MembershipStateResponse.Milestone(
                qua.getSoCuon(), qua.getMaQua(), qua.getTrangThai().name(), qua.getMaVanDon(), qua.getDiaChi(),
                daNhan ? qua.getTenQua() : null,
                daNhan ? qua.getMoTa() : null,
                daNhan ? qua.getHinhAnhUrl() : null);
    }
}
