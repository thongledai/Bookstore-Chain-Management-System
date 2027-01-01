package com.bookloop.service.payment;

import com.bookloop.dto.mystery.MysteryOrderRequest;
import com.bookloop.service.mystery.MysteryOrderService;
import com.bookloop.service.mystery.MysteryStockService;
import com.bookloop.entity.membership.MembershipPlan;
import com.bookloop.repository.membership.MembershipPlanRepository;
import com.bookloop.service.membership.BookHoldService;
import com.bookloop.service.membership.MembershipService;
import org.springframework.context.ApplicationEventPublisher;
import com.bookloop.repository.identity.AccountRepository;
import com.bookloop.constant.auth.Role;
import com.bookloop.config.payment.PaymentProperties;
import com.bookloop.constant.order.PaymentMethod;
import com.bookloop.constant.payment.PaymentSessionStatus;
import com.bookloop.dto.order.CreateOrderRequest;
import com.bookloop.dto.order.OrderPreview;
import com.bookloop.dto.payment.PaymentConfigResponse;
import com.bookloop.dto.payment.PaymentSessionResponse;
import com.bookloop.entity.catalog.Book;
import com.bookloop.entity.payment.PaymentSession;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.catalog.BookRepository;
import com.bookloop.repository.identity.UserRepository;
import com.bookloop.repository.payment.PaymentSessionRepository;
import com.bookloop.service.order.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Tạo phiên chuyển khoản và giữ hàng, khách hủy, hết hạn. Tiền về thì xem PaymentConfirmationService.
 *
 * Giữ hàng là trừ thẳng vào kho, trả thì cộng lại. Đổi trạng thái phải khóa phiên trước để hết hạn, hủy và tiền về
 * không giẫm nhau.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentSessionService {

    public static final String TIEN_TO_MA = "OB";
    public static final int SO_KY_TU_MA = 8;
    // Bỏ 0, 1, I, O cho khách khỏi gõ nhầm
    public static final String BANG_KY_TU_MA = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";

    private static final String CHO_THANH_TOAN = PaymentSessionStatus.CHO_THANH_TOAN.name();
    private static final TypeReference<List<OrderPreview.Line>> KIEU_GIU_HANG = new TypeReference<>() {
    };

    private final PaymentProperties properties;
    private final PaymentSessionRepository paymentSessionRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;
    private final OrderService orderService;
    private final VietQrLinkBuilder vietQrLinkBuilder;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;
    private final AccountRepository accountRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final MembershipPlanRepository membershipPlanRepository;
    private final BookHoldService bookHoldService;
    private final MysteryOrderService mysteryOrderService;
    private final MysteryStockService mysteryStockService;

    private final SecureRandom random = new SecureRandom();

    public PaymentConfigResponse getConfig() {
        return new PaymentConfigResponse(properties.isEnabled(), properties.getSessionMinutes());
    }

    @Transactional
    public PaymentSessionResponse createSession(Integer maND, CreateOrderRequest request) {
        if (!properties.isEnabled()) {
            throw new BusinessException("Sàn chưa bật thanh toán chuyển khoản");
        }

        // Khách bấm thanh toán lại thì nhả phiên cũ trước, không thì chính họ bị báo hết hàng
        for (Integer maPhienCu : paymentSessionRepository.findIdsByNguoiMuaAndTrangThai(maND, CHO_THANH_TOAN)) {
            ketThucNeuDangCho(maPhienCu, PaymentSessionStatus.DA_HUY);
        }

        request.setPhuongThucTT(PaymentMethod.CHUYEN_KHOAN.name());
        OrderPreview preview = orderService.previewOrder(maND, request);
        if (preview.tongThanhToan().signum() <= 0) {
            throw new BusinessException("Đơn này đã được giảm hết tiền, bạn chọn thanh toán khi nhận hàng nhé");
        }

        for (OrderPreview.Line line : preview.lines()) {
            doiTonKho(line.maSach(), -line.soLuong());
        }

        PaymentSession phien = paymentSessionRepository.save(PaymentSession.builder()
                .nguoiMua(userRepository.getReferenceById(maND))
                .maThanhToan(taoMaThanhToan())
                .soTien(preview.tongThanhToan())
                .trangThai(CHO_THANH_TOAN)
                .hetHanLuc(LocalDateTime.now().plusMinutes(properties.getSessionMinutes()))
                .yeuCauJson(objectMapper.writeValueAsString(request))
                .giuHangJson(objectMapper.writeValueAsString(preview.lines()))
                .daTraKho(false)
                .build());

        return toResponse(phien);
    }

    @Transactional
    public PaymentSessionResponse createMysterySession(Integer maND, MysteryOrderRequest request) {
        if (!properties.isEnabled()) {
            throw new BusinessException("Sàn chưa bật thanh toán chuyển khoản");
        }
        for (Integer maPhienCu : paymentSessionRepository.findIdsByNguoiMuaAndTrangThai(maND, CHO_THANH_TOAN)) {
            ketThucNeuDangCho(maPhienCu, PaymentSessionStatus.DA_HUY);
        }
        MysteryOrderService.Snapshot tui = mysteryOrderService.reserve(maND, request);
        return toResponse(paymentSessionRepository.save(PaymentSession.builder()
                .nguoiMua(userRepository.getReferenceById(maND))
                .maThanhToan(taoMaThanhToan())
                .soTien(tui.tongThanhToan())
                .trangThai(CHO_THANH_TOAN)
                .hetHanLuc(LocalDateTime.now().plusMinutes(properties.getSessionMinutes()))
                .yeuCauJson(objectMapper.writeValueAsString(tui))
                .giuHangJson(objectMapper.writeValueAsString(
                        tui.sach().stream().map(s -> new OrderPreview.Line(s.maSach(), 1)).toList()))
                .daTraKho(false)
                .laTuiMu(true)
                .build()));
    }

    public MysteryOrderService.Snapshot mysteryOf(PaymentSession phien) {
        return objectMapper.readValue(phien.getYeuCauJson(), MysteryOrderService.Snapshot.class);
    }

    @Transactional
    public PaymentSessionResponse createMembershipSession(Integer maND, Integer maGoi) {
        if (!properties.isEnabled()) {
            throw new BusinessException("Sàn chưa bật thanh toán chuyển khoản");
        }
        MembershipPlan goi = membershipPlanRepository.findById(maGoi)
                .filter(MembershipPlan::isDangBan)
                .orElseThrow(() -> new BusinessException("Gói hội viên này hiện không bán"));
        for (Integer maPhienCu : paymentSessionRepository.findMembershipIds(maND, CHO_THANH_TOAN)) {
            ketThucNeuDangCho(maPhienCu, PaymentSessionStatus.DA_HUY);
        }
        return toResponse(paymentSessionRepository.save(PaymentSession.builder()
                .nguoiMua(userRepository.getReferenceById(maND))
                .maThanhToan(taoMaThanhToan())
                .soTien(goi.getGia())
                .trangThai(CHO_THANH_TOAN)
                .hetHanLuc(LocalDateTime.now().plusMinutes(properties.getSessionMinutes()))
                .yeuCauJson(objectMapper.writeValueAsString(
                        new MembershipService.Purchase(goi.getTen(), goi.getSoThang(), goi.getGia())))
                .giuHangJson("[]")
                .daTraKho(false)
                .maGoiHoiVien(goi.getMaGoi())
                .build()));
    }

    public MembershipService.Purchase membershipPurchaseOf(PaymentSession phien) {
        return objectMapper.readValue(phien.getYeuCauJson(), MembershipService.Purchase.class);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void restoreHolds(PaymentSession phien) {
        for (OrderPreview.Line line : objectMapper.readValue(phien.getGiuHangJson(), KIEU_GIU_HANG)) {
            bookHoldService.restoreAfterPayment(phien.getNguoiMua().getMaND(), line.maSach());
        }
    }

    @Transactional(readOnly = true)
    public PaymentSessionResponse getSession(Integer maND, Integer maPhien) {
        return toResponse(phienCuaKhach(paymentSessionRepository.findById(maPhien).orElse(null), maND));
    }

    @Transactional
    public PaymentSessionResponse cancelSession(Integer maND, Integer maPhien) {
        PaymentSession phien = phienCuaKhach(paymentSessionRepository.findByIdForUpdate(maPhien).orElse(null), maND);

        if (CHO_THANH_TOAN.equals(phien.getTrangThai())) {
            releaseStock(phien);
            restoreHolds(phien);
            phien.setTrangThai(PaymentSessionStatus.DA_HUY.name());
            paymentSessionRepository.save(phien);
            notifyStatusChanged(phien);
        }

        return toResponse(phien);
    }

    /** Trả sách đang giữ về kho. Gọi mấy lần cũng chỉ trả một lần. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void releaseStock(PaymentSession phien) {
        if (phien.isDaTraKho()) {
            return;
        }
        for (OrderPreview.Line line : objectMapper.readValue(phien.getGiuHangJson(), KIEU_GIU_HANG)) {
            doiTonKho(line.maSach(), line.soLuong());
        }
        if (Boolean.TRUE.equals(phien.getLaTuiMu())) {
            mysteryStockService.returnQuota(mysteryOf(phien).sach().stream().map(MysteryStockService.Line::maSach).toList());
        }
        phien.setDaTraKho(true);
        paymentSessionRepository.save(phien);
    }

    /** Nội dung đặt hàng lưu lúc tạo phiên */
    public CreateOrderRequest orderRequestOf(PaymentSession phien) {
        return objectMapper.readValue(phien.getYeuCauJson(), CreateOrderRequest.class);
    }

    /**
     * Dọn các phiên hết hạn, mỗi phiên một transaction để một phiên lỗi không kéo theo phiên khác.
     * Tiền về muộn thì PaymentConfirmationService vẫn xử lý.
     */
    @Scheduled(fixedDelayString = "${payment.expiry-check-ms:30000}")
    public void expireSessions() {
        List<Integer> quaHan = paymentSessionRepository.findIdsHetHan(CHO_THANH_TOAN, LocalDateTime.now());

        for (Integer maPhien : quaHan) {
            try {
                transactionTemplate.executeWithoutResult(status -> {
                    PaymentSession phien = paymentSessionRepository.findByIdForUpdate(maPhien).orElse(null);
                    // Khóa xong phải xem lại, biết đâu tiền vừa về
                    if (phien != null
                            && CHO_THANH_TOAN.equals(phien.getTrangThai())
                            && phien.getHetHanLuc().isBefore(LocalDateTime.now())) {
                        releaseStock(phien);
                        restoreHolds(phien);
                        phien.setTrangThai(PaymentSessionStatus.HET_HAN.name());
                        paymentSessionRepository.save(phien);
                        notifyStatusChanged(phien);
                    }
                });
            } catch (RuntimeException ex) {
                log.warn("Không dọn được phiên thanh toán {}: {}", maPhien, ex.getMessage());
            }
        }
    }

    public PaymentSessionResponse toResponse(PaymentSession phien) {
        PaymentProperties.Bank bank = properties.getBank();
        long conLai = Math.max(0, Duration.between(LocalDateTime.now(), phien.getHetHanLuc()).getSeconds());

        return new PaymentSessionResponse(
                phien.getMaPhien(),
                phien.getMaThanhToan(),
                phien.getSoTien(),
                phien.getTrangThai(),
                phien.getHetHanLuc(),
                conLai,
                vietQrLinkBuilder.build(
                        bank.getBin(), bank.getAccountNo(), bank.getAccountName(),
                        phien.getSoTien(), phien.getMaThanhToan()
                ),
                bank.getBin(),
                bank.getAccountNo(),
                bank.getAccountName(),
                phien.getDonHang() == null ? null : phien.getDonHang().getMaDH(),
                phien.getMaGoiHoiVien() != null,
                Boolean.TRUE.equals(phien.getLaTuiMu())
        );
    }

    private void ketThucNeuDangCho(Integer maPhien, PaymentSessionStatus trangThaiMoi) {
        PaymentSession phien = paymentSessionRepository.findByIdForUpdate(maPhien).orElse(null);
        if (phien == null || !CHO_THANH_TOAN.equals(phien.getTrangThai())) {
            return;
        }
        releaseStock(phien);
        restoreHolds(phien);
        phien.setTrangThai(trangThaiMoi.name());
        paymentSessionRepository.save(phien);
        notifyStatusChanged(phien);
    }

    /** Báo cho trang quét mã biết phiên vừa đổi. Phải gọi trong transaction đang đổi trạng thái, lưu xong mới gửi. */
    public void notifyStatusChanged(PaymentSession phien) {
        accountRepository
                .findByNguoiDung_MaNDAndVaiTro(phien.getNguoiMua().getMaND(), Role.KHACH_HANG.name())
                .ifPresent(taiKhoan -> eventPublisher.publishEvent(
                        new PaymentSessionChangedEvent(taiKhoan.getMaTK(), phien.getMaPhien(), phien.getTrangThai())));
    }

    private void doiTonKho(Integer maSach, int chenhLech) {
        Book sach = bookRepository.findByIdForUpdate(maSach)
                .orElseThrow(() -> new BusinessException("Sách không tồn tại: " + maSach));
        int ton = sach.getSoLuongTon() == null ? 0 : sach.getSoLuongTon();
        sach.setSoLuongTon(ton + chenhLech);
        bookRepository.save(sach);
    }

    // Không có hay của người khác thì cũng báo như nhau, để khỏi lộ
    private static PaymentSession phienCuaKhach(PaymentSession phien, Integer maND) {
        if (phien == null || !maND.equals(phien.getNguoiMua().getMaND())) {
            throw new BusinessException("Phiên thanh toán không tồn tại");
        }
        return phien;
    }

    private String taoMaThanhToan() {
        while (true) {
            StringBuilder ma = new StringBuilder(TIEN_TO_MA);
            for (int i = 0; i < SO_KY_TU_MA; i++) {
                ma.append(BANG_KY_TU_MA.charAt(random.nextInt(BANG_KY_TU_MA.length())));
            }
            if (!paymentSessionRepository.existsByMaThanhToan(ma.toString())) {
                return ma.toString();
            }
        }
    }
}
