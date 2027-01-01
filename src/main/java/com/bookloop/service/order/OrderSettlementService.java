package com.bookloop.service.order;

import com.bookloop.service.mystery.MysteryStockService;
import com.bookloop.service.membership.BookHoldService;
import com.bookloop.constant.order.OrderStatus;
import com.bookloop.constant.order.PaymentMethod;
import com.bookloop.constant.order.PaymentStatus;
import com.bookloop.entity.catalog.Book;
import com.bookloop.entity.order.OrderItem;
import com.bookloop.entity.order.Order;
import com.bookloop.entity.order.StoreOrder;
import com.bookloop.entity.payment.CommissionConfig;
import com.bookloop.entity.payment.Payment;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.catalog.BookRepository;
import com.bookloop.repository.order.OrderItemRepository;
import com.bookloop.repository.order.StoreOrderRepository;
import com.bookloop.repository.order.OrderRepository;
import com.bookloop.repository.payment.CommissionConfigRepository;
import com.bookloop.repository.payment.PaymentRepository;
import com.bookloop.service.payment.VoucherService;
import com.bookloop.service.payment.TransferService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class OrderSettlementService {

    public static final String TYPE_COD_COLLECTION = "THU_HO_COD";
    public static final String TYPE_COMMISSION = "HOA_HONG";
    public static final String TYPE_SHOP_REVENUE = "DOANH_THU_SHOP";

    private static final String GATEWAY_COD = "COD";
    private static final String TX_SUCCESS = "THANH_CONG";
    private static final String TX_CANCELLED = "DA_HUY";
    private static final String COMMISSION_ACTIVE = "HOAT_DONG";
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final OrderItemRepository orderItemRepository;
    private final CommissionConfigRepository commissionConfigRepository;
    private final PaymentRepository paymentRepository;
    private final BookRepository bookRepository;
    private final OrderRepository orderRepository;
    private final StoreOrderRepository storeOrderRepository;
    private final EntityManager entityManager;
    private final VoucherService voucherService;
    private final BookHoldService bookHoldService;
    private final MysteryStockService mysteryStockService;
    private final TransferService transferService;

    /** Tỷ lệ hoa hồng (%) áp dụng khi danh mục chưa có cấu hình chiết khấu đang hiệu lực. */
    @Value("${marketplace.commission.default-rate:5.00}")
    private BigDecimal defaultCommissionRate;

    @Transactional(propagation = Propagation.MANDATORY)
    public void settleDelivered(StoreOrder order, String maVanDon) {
        if (order.getNgayGiao() != null) {
            return; // đã chốt, tránh ghi nhận doanh thu hai lần
        }

        LocalDateTime now = LocalDateTime.now();
        List<OrderItem> lines = orderItemRepository
                .findAllByDonHangCuaHang_MaDHCHOrderByMaCTDHAsc(order.getMaDHCH());

        Map<Integer, BigDecimal> rateByCategory = new HashMap<>();
        BigDecimal commission = BigDecimal.ZERO;
        BigDecimal giamGiaShop = nz(order.getGiamGiaShop());
        BigDecimal tienHangCH = nz(order.getTienHangCH());

        for (OrderItem line : lines) {
            Integer maDM = line.getSach().getDanhMuc().getMaDM();
            BigDecimal rate = rateByCategory.computeIfAbsent(maDM, id -> commissionRate(id, now));
            BigDecimal base = nz(line.getThanhTien());
            if (giamGiaShop.signum() > 0 && tienHangCH.signum() > 0) {
                base = base.subtract(giamGiaShop.multiply(base).divide(tienHangCH, 2, RoundingMode.HALF_UP))
                        .max(BigDecimal.ZERO);
            }
            BigDecimal tien = base.multiply(rate).divide(HUNDRED, 2, RoundingMode.HALF_UP);

            line.setTyLeChietKhau(rate);
            line.setTienChietKhau(tien);
            commission = commission.add(tien);
        }
        orderItemRepository.saveAll(lines);

        BigDecimal doanhThu = nz(order.getTienHangCH())
                .subtract(nz(order.getGiamGiaShop()))
                .subtract(commission)
                .max(BigDecimal.ZERO);

        order.setCommissionTien(commission);
        order.setDoanhThuShop(doanhThu);
        order.setTienHoanTra(BigDecimal.ZERO);
        order.setTrangThaiThanhToanShop(PaymentStatus.DA_THANH_TOAN.name());
        order.setNgayGiao(now);
        storeOrderRepository.save(order);

        boolean prepaid = isPrepaid(order);
        if (!prepaid) {
            // COD: đơn vị vận chuyển thu đủ tiền hàng + phí ship từ khách khi giao thành công.
            recordTransaction(order, TYPE_COD_COLLECTION, order.getTongTienShopOrder(), maVanDon, now);
        }
        recordTransaction(order, TYPE_COMMISSION, commission, maVanDon, now);
        recordTransaction(order, TYPE_SHOP_REVENUE, doanhThu, maVanDon, now);
        // Chuyển khoản và COD: tiền của đơn đã về sàn, nên sàn phải chi phần doanh thu cho cửa hàng.
        // Khoản chi được tạm giữ tới hết hạn trả hàng.
        transferService.createStorePayout(order);

        refreshParentPaymentStatus(order.getDonHang().getMaDH());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void settleReturned(StoreOrder order) {
        if (order.getNgayHoanTra() != null) {
            return; // đã hoàn kho, tránh cộng tồn hai lần
        }

        List<OrderItem> lines = orderItemRepository
                .findAllByDonHangCuaHang_MaDHCHOrderByMaCTDHAsc(order.getMaDHCH());

        for (OrderItem line : lines) {
            Book sach = bookRepository.findByIdForUpdate(line.getSach().getMaSach())
                    .orElseThrow(() -> new BusinessException("Sách không tồn tại khi hoàn kho"));
            sach.setSoLuongTon(nz(sach.getSoLuongTon()) + line.getSoLuong());
            bookRepository.save(sach);
            bookHoldService.allocate(sach);

            line.setTyLeChietKhau(BigDecimal.ZERO);
            line.setTienChietKhau(BigDecimal.ZERO);
        }
        orderItemRepository.saveAll(lines);

        order.setCommissionTien(BigDecimal.ZERO);
        order.setDoanhThuShop(BigDecimal.ZERO);
        order.setTienHoanTra(refundAmount(order));
        mysteryStockService.returnQuotaOfOrder(order.getMaDHCH());
        order.setTrangThaiThanhToanShop(PaymentStatus.KHONG_THANH_TOAN.name());
        order.setNgayHoanTra(LocalDateTime.now());
        storeOrderRepository.save(order);
        if (isPrepaid(order)) {
            transferService.createRefundForOrder(order, "Giao hàng không thành công");
        }

        refreshParentPaymentStatus(order.getDonHang().getMaDH());
    }

    /**
     * Khách đã nhận hàng rồi trả lại và cửa hàng đã nhận lại sách: đảo toàn bộ quyết toán của đơn.
     * Hoàn cho khách tiền đã trả trừ phí vận chuyển (chặng giao đã thực hiện), kể cả đơn COD.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void settleReturnedByCustomer(StoreOrder order) {
        if (!OrderStatus.DA_GIAO.name().equals(order.getTrangThaiDonHang())) {
            throw new BusinessException("Đơn hàng không ở trạng thái đã giao");
        }
        transferService.cancelStorePayout(order);

        List<OrderItem> lines = orderItemRepository
                .findAllByDonHangCuaHang_MaDHCHOrderByMaCTDHAsc(order.getMaDHCH());
        for (OrderItem line : lines) {
            Book sach = bookRepository.findByIdForUpdate(line.getSach().getMaSach())
                    .orElseThrow(() -> new BusinessException("Sách không tồn tại khi hoàn kho"));
            sach.setSoLuongTon(nz(sach.getSoLuongTon()) + line.getSoLuong());
            bookRepository.save(sach);
            bookHoldService.allocate(sach);

            line.setTyLeChietKhau(BigDecimal.ZERO);
            line.setTienChietKhau(BigDecimal.ZERO);
        }
        orderItemRepository.saveAll(lines);

        // Hoa hồng và doanh thu đã ghi lúc giao không còn hiệu lực; khoản thu hộ COD thì vẫn đúng vì tiền đã thu.
        paymentRepository.findAllByDonHangCuaHang_MaDHCHAndLoaiGiaoDichIn(
                        order.getMaDHCH(), List.of(TYPE_COMMISSION, TYPE_SHOP_REVENUE))
                .forEach(giaoDich -> {
                    giaoDich.setTrangThaiGiaoDich(TX_CANCELLED);
                    paymentRepository.save(giaoDich);
                });

        BigDecimal giamShip = VoucherService.isShipping(order.getDonHang().getKhuyenMaiSan())
                ? nz(order.getGiamGiaSanPhanBo()) : BigDecimal.ZERO;
        BigDecimal phiShipDaTra = nz(order.getPhiShipCH()).subtract(giamShip).max(BigDecimal.ZERO);
        BigDecimal tienHoan = nz(order.getTongTienShopOrder()).subtract(phiShipDaTra).max(BigDecimal.ZERO);
        order.setTrangThaiDonHang(OrderStatus.DA_HOAN_TRA.name());
        order.setCommissionTien(BigDecimal.ZERO);
        order.setDoanhThuShop(BigDecimal.ZERO);
        order.setTienHoanTra(tienHoan);
        order.setTrangThaiThanhToanShop(PaymentStatus.KHONG_THANH_TOAN.name());
        order.setNgayHoanTra(LocalDateTime.now());
        storeOrderRepository.save(order);

        transferService.createRefundForOrder(order, tienHoan, "Khách trả hàng");
        refreshParentPaymentStatus(order.getDonHang().getMaDH());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void settleCancelled(StoreOrder order, String huyBoi, String lyDo) {
        if (OrderStatus.DA_HUY.name().equals(order.getTrangThaiDonHang())) {
            return;
        }

        List<OrderItem> lines = orderItemRepository
                .findAllByDonHangCuaHang_MaDHCHOrderByMaCTDHAsc(order.getMaDHCH());

        for (OrderItem line : lines) {
            Book sach = bookRepository.findByIdForUpdate(line.getSach().getMaSach())
                    .orElseThrow(() -> new BusinessException("Sách không tồn tại khi hoàn kho"));
            sach.setSoLuongTon(nz(sach.getSoLuongTon()) + line.getSoLuong());
            bookRepository.save(sach);
            bookHoldService.allocate(sach);
        }

        mysteryStockService.returnQuotaOfOrder(order.getMaDHCH());

        order.setTrangThaiDonHang(OrderStatus.DA_HUY.name());
        order.setCommissionTien(BigDecimal.ZERO);
        order.setDoanhThuShop(BigDecimal.ZERO);
        order.setTienHoanTra(refundAmount(order));
        order.setTrangThaiThanhToanShop(PaymentStatus.KHONG_THANH_TOAN.name());
        order.setNgayHuy(LocalDateTime.now());
        order.setHuyBoi(huyBoi);
        order.setLyDoHuy(lyDo);
        storeOrderRepository.save(order);
        if (isPrepaid(order)) {
            transferService.createRefundForOrder(order, "Đơn hàng bị hủy");
        }

        refreshParentPaymentStatus(order.getDonHang().getMaDH());
        voucherService.restoreShopVoucher(order);
        voucherService.restoreIfFullyCancelled(order.getDonHang().getMaDH());
    }

    private BigDecimal commissionRate(Integer maDM, LocalDateTime now) {
        Optional<CommissionConfig> cfg = commissionConfigRepository
                .findEffective(maDM, COMMISSION_ACTIVE, now)
                .stream()
                .filter(c -> c.getTyLeChietKhau() != null)
                .findFirst();
        return cfg.map(CommissionConfig::getTyLeChietKhau).orElse(defaultCommissionRate);
    }

    private void recordTransaction(
            StoreOrder order, String loai, BigDecimal soTien, String maVanDon, LocalDateTime now
    ) {
        if (paymentRepository.existsByDonHangCuaHang_MaDHCHAndLoaiGiaoDich(order.getMaDHCH(), loai)) {
            return;
        }
        paymentRepository.save(Payment.builder()
                .donHang(order.getDonHang())
                .donHangCuaHang(order)
                .congThanhToan(GATEWAY_COD)
                .loaiGiaoDich(loai)
                .maGiaoDichCong(maVanDon)
                .soTien(nz(soTien))
                .trangThaiGiaoDich(TX_SUCCESS)
                .thoiGianTT(now)
                .build());
    }

    /**
     * Tính lại trạng thái thanh toán của đơn tổng từ các đơn con.
     * Khóa đơn tổng trước để hai đơn con của hai cửa hàng chốt cùng lúc không ghi đè kết quả của nhau.
     */
    private void refreshParentPaymentStatus(Integer maDH) {
        // Khóa bằng EntityManager để không phải sửa OrderRepository của module order.
        Order parent = Optional.ofNullable(entityManager.find(Order.class, maDH, LockModeType.PESSIMISTIC_WRITE))
                .orElseThrow(() -> new BusinessException("Đơn hàng không tồn tại"));

        List<StoreOrder> children = storeOrderRepository.findAllByDonHang_MaDHOrderByMaDHCHAsc(maDH);

        long delivered = children.stream()
                .filter(c -> OrderStatus.DA_GIAO.name().equals(c.getTrangThaiDonHang()))
                .count();
        boolean allFinal = children.stream().allMatch(c -> {
            OrderStatus st = OrderStatus.fromName(c.getTrangThaiDonHang());
            return st != null && st.isFinal();
        });

        PaymentStatus status;
        if (PaymentMethod.isPrepaid(parent.getPhuongThucTT())) {
            // Chuyển khoản: khách đã trả đủ từ đầu. Trạng thái chỉ đổi theo phần phải hoàn lại.
            long refunded = children.stream()
                    .filter(c -> OrderStatus.DA_HUY.name().equals(c.getTrangThaiDonHang())
                            || OrderStatus.DA_HOAN_TRA.name().equals(c.getTrangThaiDonHang()))
                    .count();
            if (refunded == 0) {
                status = PaymentStatus.DA_THANH_TOAN;
            } else {
                status = refunded == children.size()
                        ? PaymentStatus.KHONG_THANH_TOAN
                        : PaymentStatus.THANH_TOAN_MOT_PHAN;
            }
        } else if (delivered == children.size()) {
            status = PaymentStatus.DA_THANH_TOAN;
        } else if (delivered > 0) {
            status = PaymentStatus.THANH_TOAN_MOT_PHAN;
        } else {
            status = allFinal ? PaymentStatus.KHONG_THANH_TOAN : PaymentStatus.CHO_THANH_TOAN;
        }

        parent.setTrangThaiThanhToan(status.name());
        orderRepository.save(parent);
    }

    private static boolean isPrepaid(StoreOrder order) {
        return PaymentMethod.isPrepaid(order.getDonHang().getPhuongThucTT());
    }

    /** COD chưa thu tiền của khách nên không phải hoàn; chuyển khoản thì hoàn cả tiền hàng lẫn phí vận chuyển. */
    private static BigDecimal refundAmount(StoreOrder order) {
        return isPrepaid(order) ? nz(order.getTongTienShopOrder()) : BigDecimal.ZERO;
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private static int nz(Integer v) {
        return v == null ? 0 : v;
    }
}
