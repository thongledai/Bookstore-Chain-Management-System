package com.bookloop.service.order;

import com.bookloop.service.membership.BookHoldService;
import com.bookloop.service.notification.BusinessNotificationService;
import com.bookloop.constant.order.PaymentMethod;
import com.bookloop.constant.order.PaymentStatus;
import com.bookloop.dto.order.OrderPreview;

import com.bookloop.constant.catalog.ApprovalStatus;
import com.bookloop.constant.catalog.SaleStatus;
import com.bookloop.constant.auth.Role;
import com.bookloop.constant.order.CancellationStatus;
import com.bookloop.constant.order.OrderStatus;
import com.bookloop.constant.shipping.CarrierStatus;
import com.bookloop.dto.order.CancelOrderRequest;
import com.bookloop.dto.order.CreateOrderRequest;
import com.bookloop.dto.order.OrderResponse;
import com.bookloop.dto.order.StoreOrderOptionRequest;
import com.bookloop.dto.order.StoreOrderResponse;
import com.bookloop.entity.cart.Cart;
import com.bookloop.entity.cart.CartItem;
import com.bookloop.entity.catalog.Book;
import com.bookloop.entity.catalog.Store;
import com.bookloop.entity.identity.Address;
import com.bookloop.entity.identity.User;
import com.bookloop.entity.order.Order;
import com.bookloop.entity.order.OrderCancellation;
import com.bookloop.entity.order.OrderItem;
import com.bookloop.entity.order.StoreOrder;
import com.bookloop.entity.shipping.ShippingCarrier;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.cart.CartItemRepository;
import com.bookloop.repository.cart.CartRepository;
import com.bookloop.repository.catalog.BookRepository;
import com.bookloop.repository.identity.AddressRepository;
import com.bookloop.repository.identity.UserRepository;
import com.bookloop.repository.order.OrderCancellationRepository;
import com.bookloop.repository.order.OrderItemRepository;
import com.bookloop.repository.order.OrderRepository;
import com.bookloop.repository.order.StoreOrderRepository;
import com.bookloop.repository.shipping.ShippingCarrierRepository;
import com.bookloop.service.payment.VoucherService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderService {

    private static final String PAYMENT_METHOD_COD = "COD";
    private static final String PAYMENT_STATUS_PENDING = "CHO_THANH_TOAN";
    private static final String NEW_ORDER_STATUS = OrderStatus.CHO_XU_LY.name();

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final OrderRepository orderRepository;
    private final StoreOrderRepository storeOrderRepository;
    private final OrderItemRepository orderItemRepository;
    private final AddressRepository addressRepository;
    private final UserRepository userRepository;
    private final BookRepository bookRepository;
    private final ShippingCarrierRepository shippingCarrierRepository;
    private final OrderMapper orderMapper;
    private final OrderCancellationRepository orderCancellationRepository;
    private final OrderSettlementService settlementService;
    private final VoucherService voucherService;
    private final BookHoldService bookHoldService;
    private final OrderRealtimeService orderRealtimeService;
    private final BusinessNotificationService businessNotificationService;

    @Transactional
    public OrderResponse createOrder(Integer maND, CreateOrderRequest request) {
        // Chỗ này chỉ cho COD. Chuyển khoản thì qua /api/payment/sessions,
        // tiền về rồi mới gọi createPaidOrder
        if (!PAYMENT_METHOD_COD.equalsIgnoreCase(request.getPhuongThucTT().trim())) {
            throw new BusinessException("Đặt hàng trực tiếp chỉ hỗ trợ COD. Chuyển khoản vui lòng thanh toán qua mã VietQR");
        }

        return buildOrderResponse(
                saveOrder(prepareOrder(maND, request), PAYMENT_METHOD_COD, PAYMENT_STATUS_PENDING)
        );
    }

    /** Tính tiền y như đặt thật nhưng không lưu, để biết số tiền và sách cần giữ trước khi hiện QR */
    @Transactional
    public OrderPreview previewOrder(Integer maND, CreateOrderRequest request) {
        PreparedOrder prepared = prepareOrder(maND, request);

        List<OrderPreview.Line> previewLines = prepared.drafts().stream()
                .flatMap(draft -> draft.lines().stream())
                .map(line -> new OrderPreview.Line(
                        line.sach().getMaSach(),
                        line.cartItem().getSoLuong()
                ))
                .toList();

        return new OrderPreview(prepared.tongThanhToan(), previewLines);
    }

    /** Tạo đơn đã chuyển khoản xong. Không có API nào gọi thẳng vào, chỉ gọi khi tiền đã về. */
    @Transactional
    public OrderResponse createPaidOrder(Integer maND, CreateOrderRequest request) {
        return buildOrderResponse(
                saveOrder(
                        prepareOrder(maND, request),
                        PaymentMethod.CHUYEN_KHOAN.name(),
                        PaymentStatus.DA_THANH_TOAN.name()
                )
        );
    }

    private PreparedOrder prepareOrder(Integer maND, CreateOrderRequest request) {
        User nguoiMua = userRepository.findById(maND)
                .orElseThrow(() -> new BusinessException("Người dùng không tồn tại"));

        Address diaChi = addressRepository
                .findByMaDiaChiAndNguoiDung_MaND(request.getMaDiaChi(), maND)
                .orElseThrow(() -> new BusinessException(
                        "Địa chỉ giao hàng không tồn tại hoặc không thuộc tài khoản của bạn"
                ));

        Cart cart = cartRepository.findByMaND(maND)
                .orElseThrow(() -> new BusinessException("Giỏ hàng đang trống"));

        // Khóa giỏ, lỡ bấm đặt hai lần cũng không ra hai đơn
        cart = cartRepository.findByIdForUpdate(cart.getMaGioHang())
                .orElseThrow(() -> new BusinessException("Giỏ hàng không tồn tại"));

        List<CartItem> allCartItems =
                cartItemRepository.findAllByGioHang(cart.getMaGioHang());

        if (allCartItems.isEmpty()) {
            throw new BusinessException("Giỏ hàng đang trống");
        }

        // Chỉ lấy những dòng khách đã tích
        Set<Integer> selectedIds = new HashSet<>(request.getMaCTGioHangs());

        List<CartItem> cartItems = allCartItems.stream()
                .filter(ct -> selectedIds.contains(ct.getMaCTGioHang()))
                .toList();

        if (cartItems.isEmpty() || cartItems.size() != selectedIds.size()) {
            throw new BusinessException(
                    "Sản phẩm được chọn không còn trong giỏ hàng. Bạn quay lại giỏ hàng và chọn lại nhé"
            );
        }

        List<CheckoutLine> lines = new ArrayList<>();
        for (CartItem cartItem : cartItems) {
            Integer maSach = cartItem.getSach().getMaSach();

            Book sach = bookRepository.findByIdForUpdate(maSach)
                    .orElseThrow(() -> new BusinessException(
                            "Sách không tồn tại: " + maSach
                    ));

            bookHoldService.useHold(maND, sach);
            validateCanOrder(sach, maND, cartItem.getSoLuong());

            BigDecimal donGia = sach.getGiaBan();
            BigDecimal thanhTien = donGia.multiply(
                    BigDecimal.valueOf(cartItem.getSoLuong())
            );

            lines.add(new CheckoutLine(cartItem, sach, donGia, thanhTien));
        }

        // Mỗi cửa hàng tách thành một đơn riêng
        Map<Integer, List<CheckoutLine>> linesByStore = lines.stream()
                .collect(Collectors.groupingBy(
                        l -> l.sach().getCuaHang().getMaCH(),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        // Mỗi cửa hàng phải chọn đúng một hãng
        Map<Integer, StoreOrderOptionRequest> optionsByStore =
                indexStoreOptions(request.getStoreOrders(), linesByStore);

        Map<Integer, ShippingCarrier> carrierCache = new HashMap<>();
        List<StoreDraft> drafts = new ArrayList<>();

        for (Map.Entry<Integer, List<CheckoutLine>> entry : linesByStore.entrySet()) {
            List<CheckoutLine> storeLines = entry.getValue();
            StoreOrderOptionRequest option = optionsByStore.get(entry.getKey());

            ShippingCarrier carrier = carrierCache.computeIfAbsent(
                    option.getMaDVVC(), this::loadActiveCarrier
            );

            BigDecimal tienHangCH = storeLines.stream()
                    .map(CheckoutLine::thanhTien)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal phiShipCH = Optional.ofNullable(carrier.getPhiVanChuyen())
                    .orElse(BigDecimal.ZERO);

            drafts.add(new StoreDraft(
                    storeLines.get(0).sach().getCuaHang(),
                    storeLines,
                    carrier,
                    normalizeNote(option.getGhiChu()),
                    tienHangCH,
                    phiShipCH
            ));
        }

        BigDecimal tongTienHang = drafts.stream()
                .map(StoreDraft::tienHang)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal tongPhiShip = drafts.stream()
                .map(StoreDraft::phiShip)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<Integer, VoucherService.AppliedVoucher> shopVouchers = new HashMap<>();
        drafts.stream()
                .sorted(Comparator.comparing(d -> d.cuaHang().getMaCH()))
                .forEach(draft -> {
                    Integer maCH = draft.cuaHang().getMaCH();
                    String code = optionsByStore.get(maCH).getCodeVoucherShop();
                    if (code != null && !code.isBlank()) {
                        shopVouchers.put(maCH, voucherService.lockAndApplyShop(code, maCH, draft.tienHang()));
                    }
                });

        BigDecimal tongGiamGiaShop = shopVouchers.values().stream()
                .map(VoucherService.AppliedVoucher::giamGia)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        VoucherService.AppliedVoucher voucher = null;
        BigDecimal giamGiaSan = BigDecimal.ZERO;
        if (request.getCodeVoucherSan() != null && !request.getCodeVoucherSan().isBlank()) {
            voucher = voucherService.capDiscount(
                    voucherService.lockAndApplyDiscount(request.getCodeVoucherSan(), maND, tongTienHang),
                    tongTienHang.subtract(tongGiamGiaShop)
            );
            giamGiaSan = voucher.giamGia();
        }

        VoucherService.AppliedVoucher voucherShip = null;
        BigDecimal giamGiaShip = BigDecimal.ZERO;
        if (request.getCodeVoucherShip() != null && !request.getCodeVoucherShip().isBlank()) {
            voucherShip = voucherService.lockAndApplyShipping(
                    request.getCodeVoucherShip(), maND, tongTienHang, tongPhiShip);
            giamGiaShip = voucherShip.giamGia();
        }

        List<BigDecimal> giamGiaPhanBo = voucherService.allocate(
                giamGiaSan,
                drafts.stream().map(StoreDraft::tienHang).toList(),
                drafts.stream()
                        .map(d -> d.tienHang().subtract(shopDiscountOf(shopVouchers, d)))
                        .toList()
        );

        List<BigDecimal> phiShips = drafts.stream().map(StoreDraft::phiShip).toList();
        List<BigDecimal> giamShipPhanBo = voucherService.allocate(giamGiaShip, phiShips, phiShips);

        BigDecimal tongGiamGia = giamGiaSan.add(giamGiaShip).add(tongGiamGiaShop);
        BigDecimal tongThanhToan = tongTienHang
                .add(tongPhiShip)
                .subtract(tongGiamGia);

        return new PreparedOrder(
                nguoiMua, diaChi, cartItems, drafts, voucher, voucherShip, shopVouchers, giamGiaPhanBo, giamShipPhanBo,
                tongTienHang, tongPhiShip, giamGiaSan, giamGiaShip, tongGiamGia, tongThanhToan
        );
    }

    private Order saveOrder(PreparedOrder prepared, String phuongThucTT, String trangThaiThanhToan) {
        Address diaChi = prepared.diaChi();
        User nguoiMua = prepared.nguoiMua();
        VoucherService.AppliedVoucher voucher = prepared.voucher();
        VoucherService.AppliedVoucher voucherShip = prepared.voucherShip();
        Map<Integer, VoucherService.AppliedVoucher> shopVouchers = prepared.shopVouchers();
        BigDecimal giamGiaSan = prepared.giamGiaSan();
        List<BigDecimal> giamGiaPhanBo = prepared.giamGiaPhanBo();
        BigDecimal tongTienHang = prepared.tongTienHang();
        BigDecimal tongPhiShip = prepared.tongPhiShip();
        BigDecimal tongGiamGia = prepared.tongGiamGia();
        BigDecimal tongThanhToan = prepared.tongThanhToan();
        List<StoreDraft> drafts = prepared.drafts();
        List<CartItem> cartItems = prepared.cartItems();

        Order donHang = Order.builder()
                .nguoiMua(nguoiMua)
                .khuyenMaiSan(voucher == null ? null : voucher.promotion())
                .giamGiaSan(giamGiaSan)
                .khuyenMaiShip(voucherShip == null ? null : voucherShip.promotion())
                .giamGiaShip(prepared.giamGiaShip())
                .tongTienHang(tongTienHang)
                .tongPhiShip(tongPhiShip)
                .tongGiamGia(tongGiamGia)
                .tongThanhToan(tongThanhToan)
                .phuongThucTT(phuongThucTT)
                .trangThaiThanhToan(trangThaiThanhToan)
                .diaChiGiao(diaChi)
                .tenNguoiNhan(diaChi.getTenNguoiNhan())
                .soDienThoaiNhan(diaChi.getSoDienThoai())
                .tinhThanhGiao(diaChi.getTinhThanh())
                .quanHuyenGiao(diaChi.getQuanHuyen())
                .phuongXaGiao(diaChi.getPhuongXa())
                .diaChiGiaoChiTiet(diaChi.getDiaChiChiTiet())
                .build();

        donHang = orderRepository.save(donHang);

        if (voucher != null) {
            voucherService.recordUsage(voucher, donHang, null, nguoiMua);
        }
        if (voucherShip != null) {
            voucherService.recordUsage(voucherShip, donHang, null, nguoiMua);
        }

        for (int i = 0; i < drafts.size(); i++) {
            StoreDraft draft = drafts.get(i);
            BigDecimal giamGiaSanPhanBo = giamGiaPhanBo.get(i);
            BigDecimal giamShip = prepared.giamShipPhanBo().get(i);
            VoucherService.AppliedVoucher shopVoucher = shopVouchers.get(draft.cuaHang().getMaCH());
            BigDecimal giamGiaShop = shopDiscountOf(shopVouchers, draft);

            StoreOrder dhch = StoreOrder.builder()
                    .donHang(donHang)
                    .cuaHang(draft.cuaHang())
                    .donViVanChuyen(draft.carrier())
                    .khuyenMaiShop(shopVoucher == null ? null : shopVoucher.promotion())
                    .giamGiaShop(giamGiaShop)
                    .giamGiaSanPhanBo(giamGiaSanPhanBo)
                    .giamShipPhanBo(giamShip)
                    .tienHangCH(draft.tienHang())
                    .phiShipCH(draft.phiShip())
                    .commissionTien(BigDecimal.ZERO)
                    .tongTienShopOrder(draft.tienHang().add(draft.phiShip())
                            .subtract(giamGiaShop).subtract(giamGiaSanPhanBo).subtract(giamShip))
                    .trangThaiDonHang(NEW_ORDER_STATUS)
                    .trangThaiThanhToanShop(trangThaiThanhToan)
                    .tienHoanTra(BigDecimal.ZERO)
                    .ghiChu(draft.ghiChu())
                    .build();

            dhch = storeOrderRepository.save(dhch);

            if (shopVoucher != null) {
                voucherService.recordUsage(shopVoucher, donHang, dhch, nguoiMua);
            }

            for (CheckoutLine line : draft.lines()) {
                OrderItem chiTiet = OrderItem.builder()
                        .donHangCuaHang(dhch)
                        .sach(line.sach())
                        .soLuong(line.cartItem().getSoLuong())
                        .donGia(line.donGia())
                        .thanhTien(line.thanhTien())
                        .tyLeChietKhau(BigDecimal.ZERO)
                        .tienChietKhau(BigDecimal.ZERO)
                        .build();

                orderItemRepository.save(chiTiet);

                // Sách đã khóa nên không lo hai người trừ kho đè nhau
                line.sach().setSoLuongTon(
                        line.sach().getSoLuongTon() - line.cartItem().getSoLuong()
                );
                bookRepository.save(line.sach());
                bookHoldService.closeAfterOrder(nguoiMua.getMaND(), line.sach().getMaSach());
            }

            // Cửa hàng đang mở trang sẽ thấy đơn này ngay
            orderRealtimeService.notifyChanged(dhch);
            businessNotificationService.newOrder(dhch);
        }

        // Chỉ xóa những dòng đã đặt, còn lại để nguyên trong giỏ
        cartItemRepository.deleteAll(cartItems);
        cartItemRepository.flush();

        return donHang;
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getMyOrders(Integer maND) {
        return orderRepository.findAllByNguoiMua(maND).stream()
                .map(this::buildOrderResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getMyOrder(Integer maND, Integer maDH) {
        Order donHang = orderRepository.findById(maDH)
                .orElseThrow(() -> new BusinessException("Đơn hàng không tồn tại"));

        if (donHang.getNguoiMua() == null
                || !maND.equals(donHang.getNguoiMua().getMaND())) {
            throw new BusinessException("Bạn không có quyền xem đơn hàng này");
        }

        return buildOrderResponse(donHang);
    }

    @Transactional
    public OrderResponse cancelStoreOrder(Integer maND, Integer maDHCH, String lyDo) {
        String reason = CancelOrderRequest.normalize(lyDo);

        StoreOrder order = storeOrderRepository.findByIdForUpdate(maDHCH)
                .filter(o -> o.getDonHang().getNguoiMua() != null
                        && maND.equals(o.getDonHang().getNguoiMua().getMaND()))
                .orElseThrow(() -> new BusinessException("Đơn hàng không tồn tại"));

        String status = order.getTrangThaiDonHang();

        if (OrderStatus.CHO_XU_LY.name().equals(status)) {
            settlementService.settleCancelled(order, Role.KHACH_HANG.name(), reason);
            businessNotificationService.customerCancelledOrder(order, reason);
        } else if (OrderStatus.DA_XAC_NHAN.name().equals(status)) {
            if (orderCancellationRepository.existsByDonHangCuaHang_MaDHCH(maDHCH)) {
                throw new BusinessException("Bạn đã gửi yêu cầu hủy cho đơn hàng này");
            }
            orderCancellationRepository.save(OrderCancellation.builder()
                    .donHangCuaHang(order)
                    .nguoiDung(userRepository.getReferenceById(maND))
                    .lyDo(reason)
                    .trangThaiYeuCau(CancellationStatus.CHO_DUYET.name())
                    .build());
            businessNotificationService.customerRequestedCancel(order, reason);
        } else {
            throw new BusinessException("Đơn hàng đã được đơn vị vận chuyển tiếp nhận, không thể hủy");
        }

        orderRealtimeService.notifyChanged(order);
        return buildOrderResponse(order.getDonHang());
    }

    private Map<Integer, StoreOrderOptionRequest> indexStoreOptions(
            List<StoreOrderOptionRequest> options,
            Map<Integer, List<CheckoutLine>> linesByStore
    ) {
        if (options == null || options.isEmpty()) {
            throw new BusinessException(
                    "Bạn chưa chọn đơn vị vận chuyển cho từng cửa hàng"
            );
        }

        Map<Integer, StoreOrderOptionRequest> byStore = new LinkedHashMap<>();
        for (StoreOrderOptionRequest option : options) {
            if (!linesByStore.containsKey(option.getMaCH())) {
                throw new BusinessException(
                        "Cửa hàng #" + option.getMaCH() + " không có trong giỏ hàng của bạn"
                );
            }
            if (byStore.put(option.getMaCH(), option) != null) {
                throw new BusinessException(
                        "Mỗi cửa hàng chỉ được chọn một đơn vị vận chuyển"
                );
            }
        }

        for (Map.Entry<Integer, List<CheckoutLine>> entry : linesByStore.entrySet()) {
            if (!byStore.containsKey(entry.getKey())) {
                Store store = entry.getValue().get(0).sach().getCuaHang();
                throw new BusinessException(
                        "Bạn chưa chọn đơn vị vận chuyển cho cửa hàng \""
                                + store.getTenCuaHang() + "\""
                );
            }
        }

        return byStore;
    }

    private ShippingCarrier loadActiveCarrier(Integer maDVVC) {
        return shippingCarrierRepository
                .findByMaDVVCAndTrangThai(maDVVC, CarrierStatus.HOAT_DONG.name())
                .orElseThrow(() -> new BusinessException(
                        "Đơn vị vận chuyển không tồn tại hoặc đã ngừng hoạt động"
                ));
    }

    private String normalizeNote(String note) {
        if (note == null) {
            return null;
        }
        String trimmed = note.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private void validateCanOrder(Book sach, Integer maND, Integer soLuong) {
        if (soLuong == null || soLuong <= 0) {
            throw new BusinessException("Số lượng đặt hàng không hợp lệ");
        }

        if (!ApprovalStatus.DA_DUYET.name().equals(sach.getTrangThaiDuyet())
                || !SaleStatus.DANG_BAN.name().equals(sach.getTrangThaiBan())
                || !sach.tuaSachVaDanhMucDangBan()
                || sach.getCuaHang() == null
                || !ApprovalStatus.DA_DUYET.name().equals(
                        sach.getCuaHang().getTrangThaiDuyet())) {
            throw new BusinessException(
                    "Sách \"" + sach.getTenSach() + "\" hiện không còn được bán"
            );
        }

        if (sach.getGiaBan() == null
                || sach.getGiaBan().signum() <= 0) {
            throw new BusinessException(
                    "Sách \"" + sach.getTenSach() + "\" chưa có giá bán hợp lệ"
            );
        }

        int ton = Optional.ofNullable(sach.getSoLuongTon()).orElse(0);
        if (ton < soLuong) {
            throw new BusinessException(
                    "Sách \"" + sach.getTenSach()
                            + "\" không đủ tồn kho. Còn " + ton + " cuốn"
            );
        }

        User chuShop = sach.getCuaHang().getChuShop();
        if (chuShop != null && maND.equals(chuShop.getMaND())) {
            throw new BusinessException(
                    "Bạn không thể mua sách của chính cửa hàng mình"
            );
        }
    }

    private OrderResponse buildOrderResponse(Order donHang) {
        List<StoreOrder> stores =
                storeOrderRepository.findAllByDonHang_MaDHOrderByMaDHCHAsc(
                        donHang.getMaDH()
                );

        List<StoreOrderResponse> storeResponses =
                orderMapper.toStoreOrderResponses(stores);

        return OrderResponse.builder()
                .maDH(donHang.getMaDH())
                .maNDNguoiMua(donHang.getNguoiMua().getMaND())
                .tongTienHang(donHang.getTongTienHang())
                .tongPhiShip(donHang.getTongPhiShip())
                .tongGiamGia(donHang.getTongGiamGia())
                .codeVoucherSan(donHang.getKhuyenMaiSan() == null
                        ? null : donHang.getKhuyenMaiSan().getCode())
                .giamGiaSan(donHang.getGiamGiaSan())
                .codeVoucherShip(donHang.getKhuyenMaiShip() == null
                        ? null : donHang.getKhuyenMaiShip().getCode())
                .giamGiaShip(donHang.getGiamGiaShip())
                .tongThanhToan(donHang.getTongThanhToan())
                .phuongThucTT(donHang.getPhuongThucTT())
                .trangThaiThanhToan(donHang.getTrangThaiThanhToan())
                .maDiaChi(donHang.getDiaChiGiao() == null
                        ? null : donHang.getDiaChiGiao().getMaDiaChi())
                .tenNguoiNhan(donHang.getTenNguoiNhan())
                .soDienThoaiNhan(donHang.getSoDienThoaiNhan())
                .tinhThanhGiao(donHang.getTinhThanhGiao())
                .quanHuyenGiao(donHang.getQuanHuyenGiao())
                .phuongXaGiao(donHang.getPhuongXaGiao())
                .diaChiGiaoChiTiet(donHang.getDiaChiGiaoChiTiet())
                .ngayTao(donHang.getNgayTao())
                .storeOrders(storeResponses)
                .build();
    }

    private static BigDecimal shopDiscountOf(Map<Integer, VoucherService.AppliedVoucher> shopVouchers, StoreDraft draft) {
        VoucherService.AppliedVoucher applied = shopVouchers.get(draft.cuaHang().getMaCH());
        return applied == null ? BigDecimal.ZERO : applied.giamGia();
    }

    private record StoreDraft(
            Store cuaHang,
            List<CheckoutLine> lines,
            ShippingCarrier carrier,
            String ghiChu,
            BigDecimal tienHang,
            BigDecimal phiShip
    ) {}

    private record CheckoutLine(
            CartItem cartItem,
            Book sach,
            BigDecimal donGia,
            BigDecimal thanhTien
    ) {}

    /** Đơn đã kiểm tra và tính tiền xong, chỉ còn lưu */
    private record PreparedOrder(
            User nguoiMua,
            Address diaChi,
            List<CartItem> cartItems,
            List<StoreDraft> drafts,
            VoucherService.AppliedVoucher voucher,
            VoucherService.AppliedVoucher voucherShip,
            Map<Integer, VoucherService.AppliedVoucher> shopVouchers,
            List<BigDecimal> giamGiaPhanBo,
            List<BigDecimal> giamShipPhanBo,
            BigDecimal tongTienHang,
            BigDecimal tongPhiShip,
            BigDecimal giamGiaSan,
            BigDecimal giamGiaShip,
            BigDecimal tongGiamGia,
            BigDecimal tongThanhToan
    ) {}
}
