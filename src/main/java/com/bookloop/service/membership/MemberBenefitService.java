package com.bookloop.service.membership;

import com.bookloop.constant.payment.DiscountType;
import com.bookloop.constant.payment.PromotionStatus;
import com.bookloop.constant.payment.VoucherType;
import com.bookloop.entity.membership.MemberBenefit;
import com.bookloop.entity.membership.MembershipPeriod;
import com.bookloop.entity.payment.Promotion;
import com.bookloop.repository.membership.MemberBenefitRepository;
import com.bookloop.repository.membership.MembershipPeriodRepository;
import com.bookloop.repository.payment.PromotionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MemberBenefitService {

    private static final String KY_TU_MA = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int DO_DAI_MA = 10;

    private final MembershipPeriodRepository periodRepository;
    private final MemberBenefitRepository benefitRepository;
    private final PromotionRepository promotionRepository;
    private final MemberProfileStore profileStore;
    private final SecureRandom random = new SecureRandom();

    @Transactional(readOnly = true)
    public Optional<MemberBenefit> current(Integer maND) {
        LocalDateTime now = LocalDateTime.now();
        return periodRepository.findActive(maND, now).flatMap(ky -> benefitRepository.findByMaKyAndThangThu(
                ky.getMaKy(), MembershipRules.monthIndex(ky.getBatDau(), ky.getSoThang(), now)));
    }

    @Transactional
    public void issue(Integer maND) {
        LocalDateTime now = LocalDateTime.now();
        MembershipPeriod ky = periodRepository.findActive(maND, now).orElse(null);
        if (ky == null) {
            return;
        }
        int thang = MembershipRules.monthIndex(ky.getBatDau(), ky.getSoThang(), now);
        if (benefitRepository.findByMaKyAndThangThu(ky.getMaKy(), thang).isPresent()) {
            return;
        }
        profileStore.lock(maND);
        if (benefitRepository.findByMaKyAndThangThu(ky.getMaKy(), thang).isPresent()) {
            return;
        }
        LocalDateTime tu = ky.getBatDau().plusMonths(thang);
        LocalDateTime den = ky.getBatDau().plusMonths(thang + 1L);
        benefitRepository.save(MemberBenefit.builder()
                .maKy(ky.getMaKy())
                .thangThu(thang)
                .freeship(createVoucher(maND, "Hội viên: miễn phí vận chuyển", DiscountType.MIEN_PHI_SHIP,
                        MembershipRules.FREESHIP_TOAN_PHAN, MembershipRules.SO_FREESHIP, tu, den))
                .voucher(createVoucher(maND, "Hội viên: voucher 10.000 đ", DiscountType.CO_DINH,
                        MembershipRules.GIA_TRI_VOUCHER, MembershipRules.SO_VOUCHER, tu, den))
                .batDau(tu)
                .ketThuc(den)
                .build());
    }

    private Promotion createVoucher(Integer maND, String ten, DiscountType loai, BigDecimal giaTri, int soLuot,
                                    LocalDateTime tu, LocalDateTime den) {
        return promotionRepository.save(Promotion.builder()
                .code(newCode())
                .tenKhuyenMai(ten)
                .loaiVoucher(VoucherType.VOUCHER_SAN.name())
                .loaiGiamGia(loai.name())
                .giaTriGiam(giaTri)
                .giaTriDonToiThieu(BigDecimal.ZERO)
                .soLuong(soLuot)
                .daSuDung(0)
                .ngayBatDau(tu)
                .ngayKetThuc(den.minusSeconds(1))
                .trangThai(PromotionStatus.HOAT_DONG.name())
                .maNguoiSoHuu(maND)
                .build());
    }

    private String newCode() {
        String code;
        do {
            StringBuilder builder = new StringBuilder("HV-");
            for (int i = 0; i < DO_DAI_MA; i++) {
                builder.append(KY_TU_MA.charAt(random.nextInt(KY_TU_MA.length())));
            }
            code = builder.toString();
        } while (promotionRepository.existsByCodeIgnoreCase(code));
        return code;
    }
}
