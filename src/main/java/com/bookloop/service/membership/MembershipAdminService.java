package com.bookloop.service.membership;

import com.bookloop.constant.membership.GiftStatus;
import com.bookloop.dto.membership.MembershipAdminResponse;
import com.bookloop.dto.membership.SaveMilestoneRequest;
import com.bookloop.dto.membership.SavePlanRequest;
import com.bookloop.entity.membership.GiftMilestone;
import com.bookloop.entity.membership.MemberGift;
import com.bookloop.entity.membership.MembershipPlan;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.membership.GiftMilestoneRepository;
import com.bookloop.repository.membership.MemberGiftRepository;
import com.bookloop.repository.membership.MembershipPeriodRepository;
import com.bookloop.repository.membership.MembershipPlanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MembershipAdminService {

    private final MembershipPlanRepository planRepository;
    private final MembershipPeriodRepository periodRepository;
    private final GiftMilestoneRepository milestoneRepository;
    private final MemberGiftRepository giftRepository;

    @Transactional(readOnly = true)
    public MembershipAdminResponse overview() {
        LocalDateTime now = LocalDateTime.now();
        List<MemberGift> quaTang = giftRepository.findAllForManager(GiftStatus.DA_THU_HOI);
        Map<Integer, Long> choQua = quaTang.stream()
                .filter(g -> g.getTenQua() == null)
                .collect(Collectors.groupingBy(MemberGift::getMaMoc, Collectors.counting()));
        return new MembershipAdminResponse(
                periodRepository.findActiveMemberIds(now).size(),
                periodRepository.sumRevenueSince(now.toLocalDate().withDayOfMonth(1).atStartOfDay()),
                quaTang.stream().filter(g -> g.getTrangThai() == GiftStatus.CHO_GUI).count(),
                planRepository.findAllByOrderBySoThangAsc().stream()
                        .map(g -> new MembershipAdminResponse.Plan(
                                g.getMaGoi(), g.getTen(), g.getSoThang(), g.getGia(), g.isDangBan()))
                        .toList(),
                milestoneRepository.findAllByOrderBySoCuonAsc().stream()
                        .map(m -> new MembershipAdminResponse.Milestone(
                                m.getMaMoc(), m.getSoCuon(), m.getTenQua(), m.getMoTa(), m.getHinhAnhUrl(),
                                m.getSoLuongTon(), m.isDangDung(), choQua.getOrDefault(m.getMaMoc(), 0L)))
                        .toList(),
                quaTang.stream()
                        .map(g -> new MembershipAdminResponse.Gift(
                                g.getMaQua(), g.getNguon().name(), g.getMaMoc(), g.getSoCuon(), g.getTenQua(),
                                g.getTrangThai().name(), g.getNguoiNhan().getHoTen(), g.getNguoiNhan().getEmail(),
                                g.getTenNguoiNhan(), g.getSoDienThoai(), g.getDiaChi(), g.getMaVanDon(),
                                g.getNgayTao(), g.getNgayGui(), g.getNgayGiao()))
                        .toList());
    }

    @Transactional
    public void savePlan(Integer maGoi, SavePlanRequest request) {
        MembershipPlan goi = planRepository.findById(maGoi)
                .orElseThrow(() -> new BusinessException("Gói hội viên không tồn tại"));
        goi.setGia(request.gia());
        goi.setDangBan(request.dangBan());
        planRepository.save(goi);
    }

    @Transactional
    public Integer saveMilestone(Integer maMoc, SaveMilestoneRequest request) {
        milestoneRepository.findBySoCuon(request.soCuon())
                .filter(m -> !m.getMaMoc().equals(maMoc))
                .ifPresent(m -> {
                    throw new BusinessException("Đã có mốc " + request.soCuon() + " cuốn");
                });
        String tenQua = clean(request.tenQua());
        if (tenQua == null && request.soLuongTon() > 0) {
            throw new BusinessException("Vui lòng nhập tên quà trước khi nhập số lượng");
        }
        GiftMilestone moc = maMoc == null ? new GiftMilestone() : milestoneRepository.findById(maMoc)
                .orElseThrow(() -> new BusinessException("Mốc quà không tồn tại"));
        moc.setSoCuon(request.soCuon());
        moc.setTenQua(tenQua);
        moc.setMoTa(clean(request.moTa()));
        moc.setHinhAnhUrl(clean(request.hinhAnhUrl()));
        moc.setSoLuongTon(request.soLuongTon());
        moc.setDangDung(request.dangDung());
        return milestoneRepository.saveAndFlush(moc).getMaMoc();
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
