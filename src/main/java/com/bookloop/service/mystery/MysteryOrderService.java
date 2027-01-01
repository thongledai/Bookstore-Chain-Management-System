package com.bookloop.service.mystery;

import com.bookloop.service.payment.VoucherService;
import com.bookloop.dto.payment.VoucherOptionResponse;
import com.bookloop.config.order.ReturnPolicy;
import com.bookloop.constant.catalog.SaleStatus;
import com.bookloop.constant.order.OrderStatus;
import com.bookloop.constant.order.PaymentMethod;
import com.bookloop.constant.order.PaymentStatus;
import com.bookloop.constant.shipping.CarrierStatus;
import com.bookloop.dto.mystery.MysteryOptionsResponse;
import com.bookloop.dto.mystery.MysteryOrderRequest;
import com.bookloop.dto.order.OrderResponse;
import com.bookloop.entity.catalog.Book;
import com.bookloop.entity.catalog.Category;
import com.bookloop.entity.identity.Address;
import com.bookloop.entity.identity.User;
import com.bookloop.entity.mystery.MysteryBag;
import com.bookloop.entity.mystery.MysteryConfig;
import com.bookloop.entity.order.Order;
import com.bookloop.entity.order.OrderItem;
import com.bookloop.entity.order.StoreOrder;
import com.bookloop.entity.shipping.ShippingCarrier;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.catalog.BookRepository;
import com.bookloop.repository.catalog.CategoryRepository;
import com.bookloop.repository.identity.AddressRepository;
import com.bookloop.repository.identity.UserRepository;
import com.bookloop.repository.mystery.MysteryBagRepository;
import com.bookloop.repository.order.OrderItemRepository;
import com.bookloop.repository.order.OrderRepository;
import com.bookloop.repository.order.StoreOrderRepository;
import com.bookloop.repository.shipping.ShippingCarrierRepository;
import com.bookloop.service.notification.BusinessNotificationService;
import com.bookloop.service.order.OrderRealtimeService;
import com.bookloop.service.order.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MysteryOrderService {

    private final MysteryConfigService configService;
    private final MysteryStockService stockService;
    private final MysteryReader reader;
    private final MysteryBagRepository bagRepository;
    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final BookRepository bookRepository;
    private final CategoryRepository categoryRepository;
    private final ShippingCarrierRepository shippingCarrierRepository;
    private final OrderRepository orderRepository;
    private final StoreOrderRepository storeOrderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderService orderService;
    private final OrderRealtimeService orderRealtimeService;
    private final BusinessNotificationService businessNotificationService;
    private final ReturnPolicy returnPolicy;
    private final VoucherService voucherService;
    private final SecureRandom random = new SecureRandom();

    public record Snapshot(
            Integer maDiaChi,
            Integer maDVVC,
            String ghiChu,
            Integer maDM,
            String theLoai,
            BigDecimal giaTui,
            BigDecimal giaTriToiThieu,
            BigDecimal giaTriToiDa,
            BigDecimal phiShip,
            String codeVoucher,
            BigDecimal giamShip,
            List<MysteryStockService.Line> sach
    ) {
        public BigDecimal tongThanhToan() {
            return giaTui.add(phiShip).subtract(giamShip == null ? BigDecimal.ZERO : giamShip);
        }
    }

    @Transactional(readOnly = true)
    public MysteryOptionsResponse options(Integer maND) {
        MysteryConfig config = configService.get();
        List<MysteryReader.Row> rows = config.isDangBat() ? reader.available(maND, config) : List.of();
        List<MysteryOptionsResponse.Option> theLoai = categoryRepository.findAll(Sort.by("tenDanhMuc")).stream()
                .filter(c -> SaleStatus.DANG_BAN.name().equals(c.getTrangThaiBan()))
                .map(c -> new MysteryOptionsResponse.Option(c.getMaDM(), c.getTenDanhMuc(), canPick(rows.stream()
                        .filter(r -> r.maDM().equals(c.getMaDM())).toList(), config)))
                .toList();
        return new MysteryOptionsResponse(config.isDangBat(), config.getGiaTui(), config.getGiaTriToiThieu(),
                config.getGiaTriToiDa(), returnPolicy.soNgayTraHang(), canPick(rows, config), theLoai);
    }

    @Transactional(readOnly = true)
    public List<VoucherOptionResponse> shippingVouchers(Integer maND) {
        return voucherService.listShipping(maND, configService.get().getGiaTui());
    }

    @Transactional
    public Snapshot reserve(Integer maND, MysteryOrderRequest request) {
        MysteryConfig config = configService.get();
        if (!config.isDangBat()) {
            throw new BusinessException("Túi mù sách đang tạm ngừng bán");
        }
        addressRepository.findByMaDiaChiAndNguoiDung_MaND(request.maDiaChi(), maND)
                .orElseThrow(() -> new BusinessException("Địa chỉ giao hàng không tồn tại"));
        ShippingCarrier carrier = carrier(request.maDVVC());
        String theLoai = request.maDM() == null ? null : categoryRepository.findById(request.maDM())
                .map(Category::getTenDanhMuc)
                .orElseThrow(() -> new BusinessException("Thể loại không tồn tại"));
        String ghiChu = request.ghiChu() == null || request.ghiChu().isBlank() ? null : request.ghiChu().trim();
        List<MysteryStockService.Line> sach = stockService.pickAndTake(maND, request.maDM(), config);
        String code = request.codeVoucher() == null || request.codeVoucher().isBlank() ? null : request.codeVoucher().trim();
        BigDecimal giamShip = code == null ? BigDecimal.ZERO
                : voucherService.lockAndApplyShipping(code, maND, config.getGiaTui(), fee(carrier)).giamGia();
        return new Snapshot(request.maDiaChi(), request.maDVVC(), ghiChu, request.maDM(), theLoai, config.getGiaTui(),
                config.getGiaTriToiThieu(), config.getGiaTriToiDa(), fee(carrier), code, giamShip, sach);
    }

    @Transactional
    public OrderResponse createCod(Integer maND, MysteryOrderRequest request) {
        return save(maND, reserve(maND, request), PaymentMethod.COD.name(), PaymentStatus.CHO_THANH_TOAN.name());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public OrderResponse createPaid(Integer maND, Snapshot daChon) {
        Snapshot snapshot = daChon;
        if (!stockService.takeExact(daChon.sach())) {
            MysteryConfig config = MysteryConfig.builder()
                    .giaTui(daChon.giaTui())
                    .giaTriToiThieu(daChon.giaTriToiThieu())
                    .giaTriToiDa(daChon.giaTriToiDa())
                    .build();
            snapshot = new Snapshot(daChon.maDiaChi(), daChon.maDVVC(), daChon.ghiChu(), daChon.maDM(), daChon.theLoai(),
                    daChon.giaTui(), daChon.giaTriToiThieu(), daChon.giaTriToiDa(), daChon.phiShip(),
                    daChon.codeVoucher(), daChon.giamShip(),
                    stockService.pickAndTake(maND, daChon.maDM(), config));
        }
        return save(maND, snapshot, PaymentMethod.CHUYEN_KHOAN.name(), PaymentStatus.DA_THANH_TOAN.name());
    }

    @Transactional
    public OrderResponse open(Integer maND, Integer maDHCH) {
        StoreOrder order = storeOrderRepository.findByIdForUpdate(maDHCH)
                .filter(o -> maND.equals(o.getDonHang().getNguoiMua().getMaND()))
                .orElseThrow(() -> new BusinessException("Đơn túi mù không tồn tại"));
        MysteryBag bag = bagRepository.findByDonHangCuaHang_MaDHCH(maDHCH)
                .orElseThrow(() -> new BusinessException("Đơn túi mù không tồn tại"));
        if (!OrderStatus.DA_GIAO.name().equals(order.getTrangThaiDonHang())) {
            throw new BusinessException("Bạn mở túi được sau khi đơn giao thành công");
        }
        if (bag.getNgayMo() == null) {
            bag.setNgayMo(LocalDateTime.now());
            bagRepository.saveAndFlush(bag);
            orderRealtimeService.notifyChanged(order);
        }
        return orderService.getMyOrder(maND, order.getDonHang().getMaDH());
    }

    private boolean canPick(List<MysteryReader.Row> rows, MysteryConfig config) {
        return MysteryPicker.pick(rows.stream().map(MysteryReader.Row::sach).toList(),
                config.getGiaTriToiThieu().longValueExact(), config.getGiaTriToiDa().longValueExact(), random).isPresent();
    }

    private OrderResponse save(Integer maND, Snapshot tui, String phuongThucTT, String trangThaiThanhToan) {
        User nguoiMua = userRepository.findById(maND)
                .orElseThrow(() -> new BusinessException("Người dùng không tồn tại"));
        Address diaChi = addressRepository.findByMaDiaChiAndNguoiDung_MaND(tui.maDiaChi(), maND)
                .orElseThrow(() -> new BusinessException("Địa chỉ giao hàng không tồn tại"));
        ShippingCarrier carrier = carrier(tui.maDVVC());
        List<Book> sach = tui.sach().stream()
                .map(s -> bookRepository.findById(s.maSach())
                        .orElseThrow(() -> new BusinessException("Túi mù không còn đủ sách")))
                .toList();

        VoucherService.AppliedVoucher voucher = tui.codeVoucher() == null ? null
                : voucherService.lockAndApplyShipping(tui.codeVoucher(), maND, tui.giaTui(), tui.phiShip());
        BigDecimal giamShip = voucher == null ? BigDecimal.ZERO : voucher.giamGia();
        if (voucher != null && giamShip.compareTo(tui.giamShip()) != 0) {
            throw new BusinessException("Voucher vận chuyển đã thay đổi, số tiền không còn khớp");
        }

        Order donHang = orderRepository.save(Order.builder()
                .nguoiMua(nguoiMua)
                .khuyenMaiSan(voucher == null ? null : voucher.promotion())
                .giamGiaSan(giamShip)
                .tongTienHang(tui.giaTui())
                .tongPhiShip(tui.phiShip())
                .tongGiamGia(giamShip)
                .tongThanhToan(tui.tongThanhToan())
                .phuongThucTT(phuongThucTT)
                .trangThaiThanhToan(trangThaiThanhToan)
                .diaChiGiao(diaChi)
                .tenNguoiNhan(diaChi.getTenNguoiNhan())
                .soDienThoaiNhan(diaChi.getSoDienThoai())
                .tinhThanhGiao(diaChi.getTinhThanh())
                .quanHuyenGiao(diaChi.getQuanHuyen())
                .phuongXaGiao(diaChi.getPhuongXa())
                .diaChiGiaoChiTiet(diaChi.getDiaChiChiTiet())
                .build());
        if (voucher != null) {
            voucherService.recordUsage(voucher, donHang, null, nguoiMua);
        }
        StoreOrder donCuaHang = storeOrderRepository.save(StoreOrder.builder()
                .donHang(donHang)
                .cuaHang(sach.get(0).getCuaHang())
                .donViVanChuyen(carrier)
                .giamGiaShop(BigDecimal.ZERO)
                .giamGiaSanPhanBo(giamShip)
                .tienHangCH(tui.giaTui())
                .phiShipCH(tui.phiShip())
                .commissionTien(BigDecimal.ZERO)
                .tongTienShopOrder(tui.tongThanhToan())
                .trangThaiDonHang(OrderStatus.CHO_XU_LY.name())
                .trangThaiThanhToanShop(trangThaiThanhToan)
                .tienHoanTra(BigDecimal.ZERO)
                .ghiChu(tui.ghiChu())
                .build());

        List<BigDecimal> phanTien = MysteryPicker.splitPrice(
                tui.giaTui(), tui.sach().stream().map(MysteryStockService.Line::gia).toList());
        for (int i = 0; i < sach.size(); i++) {
            orderItemRepository.save(OrderItem.builder()
                    .donHangCuaHang(donCuaHang)
                    .sach(sach.get(i))
                    .soLuong(1)
                    .donGia(phanTien.get(i))
                    .thanhTien(phanTien.get(i))
                    .giaGoc(tui.sach().get(i).gia())
                    .tyLeChietKhau(BigDecimal.ZERO)
                    .tienChietKhau(BigDecimal.ZERO)
                    .build());
        }
        bagRepository.saveAndFlush(MysteryBag.builder()
                .donHangCuaHang(donCuaHang)
                .theLoai(tui.theLoai())
                .giaTui(tui.giaTui())
                .giaTriCamKet(tui.giaTriToiThieu())
                .tongGiaTri(tui.sach().stream().map(MysteryStockService.Line::gia).reduce(BigDecimal.ZERO, BigDecimal::add))
                .ngayTao(LocalDateTime.now())
                .build());

        orderRealtimeService.notifyChanged(donCuaHang);
        businessNotificationService.newOrder(donCuaHang);
        return orderService.getMyOrder(maND, donHang.getMaDH());
    }

    private ShippingCarrier carrier(Integer maDVVC) {
        return shippingCarrierRepository.findByMaDVVCAndTrangThai(maDVVC, CarrierStatus.HOAT_DONG.name())
                .orElseThrow(() -> new BusinessException("Đơn vị vận chuyển không tồn tại hoặc đã ngừng hoạt động"));
    }

    private static BigDecimal fee(ShippingCarrier carrier) {
        return carrier.getPhiVanChuyen() == null ? BigDecimal.ZERO : carrier.getPhiVanChuyen();
    }
}
