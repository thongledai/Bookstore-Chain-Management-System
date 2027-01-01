package com.bookloop.service.order;

import com.bookloop.dto.order.MysteryBagResponse;
import com.bookloop.entity.mystery.MysteryBag;
import com.bookloop.repository.mystery.MysteryBagRepository;
import com.bookloop.repository.order.ReturnRequestRepository;
import com.bookloop.entity.order.ReturnRequest;
import com.bookloop.dto.order.ReturnRequestDto;
import com.bookloop.config.order.ReturnPolicy;
import com.bookloop.constant.order.OrderStatus;
import com.bookloop.constant.shipping.ShipmentStatus;
import com.bookloop.dto.order.CancelRequestResponse;
import com.bookloop.dto.order.OrderItemResponse;
import com.bookloop.dto.order.ShipmentEventResponse;
import com.bookloop.dto.order.ShipmentResponse;
import com.bookloop.dto.order.StoreOrderResponse;
import com.bookloop.entity.order.OrderCancellation;
import com.bookloop.entity.order.StoreOrder;
import com.bookloop.entity.shipping.Shipment;
import com.bookloop.entity.shipping.ShipmentHistory;
import com.bookloop.entity.shipping.ShippingCarrier;
import com.bookloop.entity.system.Review;
import com.bookloop.repository.order.OrderCancellationRepository;
import com.bookloop.repository.order.OrderItemRepository;
import com.bookloop.repository.shipping.ShipmentHistoryRepository;
import com.bookloop.repository.shipping.ShipmentRepository;
import com.bookloop.repository.system.ReviewRepository;
import com.bookloop.service.catalog.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class OrderMapper {

    private final OrderItemRepository orderItemRepository;
    private final ShipmentRepository shipmentRepository;
    private final ShipmentHistoryRepository shipmentHistoryRepository;
    private final ReviewRepository reviewRepository;
    private final OrderCancellationRepository orderCancellationRepository;
    private final ReturnRequestRepository returnRequestRepository;
    private final ReturnPolicy returnPolicy;
    private final MysteryBagRepository mysteryBagRepository;

    public List<StoreOrderResponse> toStoreOrderResponses(List<StoreOrder> stores) {
        if (stores.isEmpty()) {
            return List.of();
        }

        List<Integer> ids = stores.stream().map(StoreOrder::getMaDHCH).toList();

        Map<Integer, Shipment> shipments = shipmentRepository
                .findAllByDonHangCuaHang_MaDHCHIn(ids).stream()
                .collect(Collectors.toMap(
                        v -> v.getDonHangCuaHang().getMaDHCH(),
                        Function.identity(),
                        (a, b) -> a
                ));

        Map<Integer, List<ShipmentHistory>> history = loadHistory(shipments.values());
        Map<Integer, Review> reviews = loadReviews(ids);
        Map<Integer, OrderCancellation> cancelRequests = loadCancelRequests(ids);
        Map<Integer, ReturnRequest> returnRequests = loadReturnRequests(ids);
        Map<Integer, MysteryBag> bags = loadBags(ids);

        return stores.stream()
                .map(store -> toStoreOrderResponse(store, shipments.get(store.getMaDHCH()), history, reviews,
                        cancelRequests, returnRequests, bags.get(store.getMaDHCH()), false))
                .toList();
    }

    /** Dành cho chủ cửa hàng: kèm hoa hồng và doanh thu. Phản hồi cho người mua không có hai khoản này. */
    public StoreOrderResponse toStoreOrderResponse(StoreOrder store, Shipment shipment) {
        return toStoreOrderResponse(
                store, shipment, shipment == null ? Map.of() : loadHistory(List.of(shipment)),
                loadReviews(List.of(store.getMaDHCH())), loadCancelRequests(List.of(store.getMaDHCH())),
                loadReturnRequests(List.of(store.getMaDHCH())),
                loadBags(List.of(store.getMaDHCH())).get(store.getMaDHCH()), true);
    }

    private Map<Integer, MysteryBag> loadBags(List<Integer> storeOrderIds) {
        return mysteryBagRepository.findAllByDonHangCuaHang_MaDHCHIn(storeOrderIds).stream()
                .collect(Collectors.toMap(b -> b.getDonHangCuaHang().getMaDHCH(), Function.identity()));
    }

    private Map<Integer, ReturnRequest> loadReturnRequests(List<Integer> storeOrderIds) {
        return returnRequestRepository.findAllByDonHangCuaHang_MaDHCHIn(storeOrderIds).stream()
                .collect(Collectors.toMap(r -> r.getDonHangCuaHang().getMaDHCH(), Function.identity()));
    }

    private Map<Integer, OrderCancellation> loadCancelRequests(List<Integer> storeOrderIds) {
        return orderCancellationRepository.findAllByDonHangCuaHang_MaDHCHIn(storeOrderIds).stream()
                .collect(Collectors.toMap(
                        r -> r.getDonHangCuaHang().getMaDHCH(),
                        Function.identity(),
                        (a, b) -> a.getMaYeuCau() >= b.getMaYeuCau() ? a : b
                ));
    }

    private Map<Integer, Review> loadReviews(List<Integer> storeOrderIds) {
        return reviewRepository.findAllByChiTietDonHang_DonHangCuaHang_MaDHCHIn(storeOrderIds)
                .stream()
                .collect(Collectors.toMap(
                        review -> review.getChiTietDonHang().getMaCTDH(),
                        Function.identity()
                ));
    }

    private Map<Integer, List<ShipmentHistory>> loadHistory(Collection<Shipment> shipments) {
        if (shipments.isEmpty()) {
            return Map.of();
        }
        return shipmentHistoryRepository
                .findAllByVanChuyen_MaVanChuyenInOrderByThoiGianAscMaLichSuAsc(
                        shipments.stream().map(Shipment::getMaVanChuyen).toList())
                .stream()
                .collect(Collectors.groupingBy(h -> h.getVanChuyen().getMaVanChuyen()));
    }

    private StoreOrderResponse toStoreOrderResponse(
            StoreOrder store, Shipment shipment, Map<Integer, List<ShipmentHistory>> history,
            Map<Integer, Review> reviews,
            Map<Integer, OrderCancellation> cancelRequests,
            Map<Integer, ReturnRequest> returnRequests,
            MysteryBag bag,
            boolean includeFinance
    ) {
        boolean daGiao = OrderStatus.DA_GIAO.name().equals(store.getTrangThaiDonHang());
        boolean giauSach = bag != null && !includeFinance && bag.getNgayMo() == null;
        List<OrderItemResponse> items = giauSach ? List.of() : orderItemRepository
                .findAllByDonHangCuaHang_MaDHCHOrderByMaCTDHAsc(store.getMaDHCH())
                .stream()
                .map(ct -> OrderItemResponse.builder()
                        .maCTDH(ct.getMaCTDH())
                        .maSach(ct.getSach().getMaSach())
                        .tenSach(ct.getSach().getTenSach())
                        .hinhAnhUrl(ct.getSach().getHinhAnhUrl())
                        .soLuong(ct.getSoLuong())
                        .donGia(ct.getDonGia())
                        .thanhTien(ct.getThanhTien())
                        .giaGoc(ct.getGiaGoc())
                        .coTheDanhGia(!includeFinance
                                && OrderStatus.DA_GIAO.name().equals(store.getTrangThaiDonHang())
                                && !reviews.containsKey(ct.getMaCTDH()))
                        .danhGia(reviews.containsKey(ct.getMaCTDH())
                                ? ReviewService.toResponse(reviews.get(ct.getMaCTDH())) : null)
                        .build())
                .toList();

        ShippingCarrier carrier = store.getDonViVanChuyen();
        ReturnRequest yeuCauTra = returnRequests.get(store.getMaDHCH());

        return StoreOrderResponse.builder()
                .maDHCH(store.getMaDHCH())
                .maCH(store.getCuaHang().getMaCH())
                .tenCuaHang(store.getCuaHang().getTenCuaHang())
                .tienHangCH(store.getTienHangCH())
                .phiShipCH(store.getPhiShipCH())
                .giamGiaSanPhanBo(store.getGiamGiaSanPhanBo())
                .giamGiaShop(store.getGiamGiaShop())
                .codeVoucherShop(store.getKhuyenMaiShop() == null ? null : store.getKhuyenMaiShop().getCode())
                .tongTienShopOrder(store.getTongTienShopOrder())
                .trangThaiDonHang(store.getTrangThaiDonHang())
                .tenTrangThaiDonHang(orderStatusDisplayName(store.getTrangThaiDonHang()))
                .trangThaiThanhToanShop(store.getTrangThaiThanhToanShop())
                .ghiChu(store.getGhiChu())
                .maDVVC(carrier == null ? null : carrier.getMaDVVC())
                .tenDonViVanChuyen(carrier == null ? null : carrier.getTenDonVi())
                .ngayTao(store.getDonHang() == null ? null : store.getDonHang().getNgayTao())
                .ngayXacNhan(store.getNgayXacNhan())
                .ngayGiao(store.getNgayGiao())
                .ngayHoanTra(store.getNgayHoanTra())
                .ngayHuy(store.getNgayHuy())
                .huyBoi(store.getHuyBoi())
                .lyDoHuy(store.getLyDoHuy())
                .hanTraHang(returnPolicy.hanTraHang(store.getNgayGiao()))
                .coTheTraHang(yeuCauTra == null && !giauSach && returnPolicy.conHanTraHang(store))
                .yeuCauTra(yeuCauTra == null ? null
                        : ReturnRequestDto.TomTat.from(yeuCauTra, returnPolicy.duocKhieuNai(yeuCauTra)))
                .yeuCauHuy(toCancelRequestResponse(cancelRequests.get(store.getMaDHCH())))
                .commissionTien(includeFinance && store.getNgayGiao() != null ? store.getCommissionTien() : null)
                .doanhThuShop(includeFinance && store.getNgayGiao() != null ? store.getDoanhThuShop() : null)
                .vanChuyen(shipment == null ? null
                        : toShipmentResponse(shipment, history.getOrDefault(shipment.getMaVanChuyen(), List.of())))
                .items(items)
                .tuiMu(bag == null ? null : new MysteryBagResponse(
                        bag.getTheLoai(), bag.getGiaTui(), bag.getGiaTriCamKet(),
                        giauSach ? null : bag.getTongGiaTri(), bag.getNgayMo() != null, giauSach && daGiao))
                .build();
    }

    private static CancelRequestResponse toCancelRequestResponse(OrderCancellation request) {
        if (request == null) {
            return null;
        }
        return CancelRequestResponse.builder()
                .maYeuCau(request.getMaYeuCau())
                .lyDo(request.getLyDo())
                .lyDoPhanHoi(request.getLyDoPhanHoi())
                .trangThaiYeuCau(request.getTrangThaiYeuCau())
                .ngayGui(request.getNgayGui())
                .ngayXuLy(request.getNgayXuLy())
                .build();
    }

    private static String orderStatusDisplayName(String value) {
        OrderStatus st = OrderStatus.fromName(value);
        return st == null ? value : st.getDisplayName();
    }

    private ShipmentResponse toShipmentResponse(Shipment vc, List<ShipmentHistory> history) {
        ShipmentStatus st = ShipmentStatus.fromName(vc.getTrangThaiVanChuyen());
        return ShipmentResponse.builder()
                .maVanDon(vc.getMaVanDon())
                .trangThaiVanChuyen(vc.getTrangThaiVanChuyen())
                .tenTrangThai(st == null ? vc.getTrangThaiVanChuyen() : st.getDisplayName())
                .lichSu(history.stream().map(h -> {
                    ShipmentStatus hs = ShipmentStatus.fromName(h.getTrangThai());
                    return ShipmentEventResponse.builder()
                            .trangThai(h.getTrangThai())
                            .tenTrangThai(hs == null ? h.getTrangThai() : hs.getDisplayName())
                            .ghiChu(h.getGhiChu())
                            .thoiGian(h.getThoiGian())
                            .build();
                }).toList())
                .soLanGiaoThatBai(vc.getSoLanGiaoThatBai())
                .ghiChuGiaoHang(vc.getGhiChuGiaoHang())
                .ngayCapNhat(vc.getNgayCapNhat())
                .build();
    }
}
