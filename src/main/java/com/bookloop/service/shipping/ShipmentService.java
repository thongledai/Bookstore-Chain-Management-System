package com.bookloop.service.shipping;

import com.bookloop.constant.order.CancellationStatus;
import com.bookloop.constant.order.OrderStatus;
import com.bookloop.constant.shipping.ShipmentStatus;
import com.bookloop.dto.shipping.*;
import com.bookloop.entity.order.StoreOrder;
import com.bookloop.entity.shipping.ShippingCarrier;
import com.bookloop.entity.shipping.Shipment;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.order.OrderCancellationRepository;
import com.bookloop.repository.shipping.ShipmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Trang của hãng: xem và cập nhật đơn của mình ở /shipping/{maCode}.
 *
 * Đường đi của đơn:
 *   khách chọn hãng -> cửa hàng xác nhận, có vận đơn CHO_LAY_HANG
 *   -> hãng bấm Tiếp nhận (DANG_LAY_HANG)
 *   -> DA_LAY_HANG -> DANG_GIAO -> DA_GIAO | GIAO_THAT_BAI -> DANG_GIAO (giao lại)
 *   Hỏng đủ shipping.max-delivery-attempts lần (mặc định 3) thì tự sang DA_HOAN_TRA.
 *
 * Đổi trạng thái đều qua ShipmentSyncService.applyPartnerUpdate, chung với phần gọi API.
 */
@Service
@RequiredArgsConstructor
public class ShipmentService {

    /** Những kết quả hãng được báo qua /result. Hoàn trả thì code tự chuyển. */
    private static final Set<ShipmentStatus> KET_QUA = EnumSet.of(
            ShipmentStatus.DA_GIAO, ShipmentStatus.GIAO_THAT_BAI);

    private final ShipmentRepository shipmentRepository;
    private final ShipmentSyncService syncService;
    private final ShippingCarrierResolver donViResolver;
    private final OrderCancellationRepository orderCancellationRepository;

    /** Để trang /shipping/{maCode} hiện tên hãng */
    @Transactional(readOnly = true)
    public CarrierResponse getCarrier(String maCode) {
        return CarrierResponse.from(donViResolver.require(maCode));
    }

    /**
     * Hãng nhận đơn và cử người đi lấy: CHO_LAY_HANG -> DANG_LAY_HANG.
     * Mã vận đơn có từ lúc cửa hàng xác nhận nên không đổi ở đây.
     */
    @Transactional
    public ShipmentDetailResponse acceptShipment(String maCode, AcceptShipmentRequest req) {
        ShippingCarrier dvvc = donViResolver.requireActive(maCode);

        Shipment vc = shipmentRepository.findByDonHangCuaHang_MaDHCH(req.getMaDHCH())
                // Đơn của hãng khác cũng báo y như không có
                .filter(v -> dvvc.getMaDVVC().equals(v.getDonViVanChuyen().getMaDVVC()))
                .orElseThrow(() -> new BusinessException("Đơn hàng không tồn tại"));

        if (ShipmentStatus.fromName(vc.getTrangThaiVanChuyen()) != ShipmentStatus.CHO_LAY_HANG) {
            throw new BusinessException("Đơn đã được tiếp nhận hoặc không còn ở trạng thái chờ lấy hàng");
        }

        if (orderCancellationRepository.existsByDonHangCuaHang_MaDHCHAndTrangThaiYeuCau(
                req.getMaDHCH(), CancellationStatus.CHO_DUYET.name())) {
            throw new BusinessException("Khách hàng đang yêu cầu hủy đơn này, vui lòng chờ cửa hàng xử lý");
        }

        Shipment updated = syncService.applyPartnerUpdate(
                req.getMaDHCH(), ShipmentStatus.DANG_LAY_HANG, req.getGhiChuGiaoHang());
        return toResponse(updated);
    }

    /** Chỉ cho đi đúng bước trong ShipmentStatus */
    @Transactional
    public ShipmentDetailResponse updateStatus(String maCode, Integer id, UpdateShipmentRequest req) {
        ShippingCarrier dvvc = donViResolver.requireActive(maCode);
        ShipmentStatus next = parse(req.getTrangThai());
        if (next == ShipmentStatus.DA_HOAN_TRA) {
            throw new BusinessException("Không thể tự chuyển hoàn trả. Đơn sẽ tự động hoàn trả khi giao thất bại lần thứ "
                    + syncService.getMaxDeliveryAttempts());
        }

        // Lấy mã đơn đúng hãng thôi, khóa và đọc lại thì để applyPartnerUpdate
        Integer maDHCH = shipmentRepository.findMaDHCHByIdAndDonVi(id, dvvc.getMaDVVC())
                .orElseThrow(() -> new BusinessException("Vận chuyển không tồn tại"));

        return toResponse(syncService.applyPartnerUpdate(maDHCH, next, req.getGhiChu()));
    }

    /** Chỉ nhận DA_GIAO hoặc GIAO_THAT_BAI */
    @Transactional
    public ShipmentDetailResponse updateResult(String maCode, Integer id, UpdateShipmentRequest req) {
        if (!KET_QUA.contains(parse(req.getTrangThai()))) {
            throw new BusinessException("Kết quả giao hàng chỉ gồm: DA_GIAO hoặc GIAO_THAT_BAI");
        }
        return updateStatus(maCode, id, req);
    }

    /** Cửa hàng xác nhận rồi, chờ hãng nhận */
    @Transactional(readOnly = true)
    public List<ShipmentRequestResponse> getPendingRequests(String maCode) {
        ShippingCarrier dvvc = donViResolver.require(maCode);
        return shipmentRepository.findAllByDonViVanChuyen_MaDVVCOrderByMaVanChuyenDesc(dvvc.getMaDVVC()).stream()
                .filter(v -> ShipmentStatus.fromName(v.getTrangThaiVanChuyen()) == ShipmentStatus.CHO_LAY_HANG)
                .filter(v -> OrderStatus.DA_XAC_NHAN.name().equals(v.getDonHangCuaHang().getTrangThaiDonHang()))
                .filter(v -> !orderCancellationRepository.existsByDonHangCuaHang_MaDHCHAndTrangThaiYeuCau(
                        v.getDonHangCuaHang().getMaDHCH(), CancellationStatus.CHO_DUYET.name()))
                .map(v -> {
                    StoreOrder d = v.getDonHangCuaHang();
                    return ShipmentRequestResponse.builder()
                            .maDHCH(d.getMaDHCH())
                            .maDH(d.getDonHang().getMaDH())
                            .maDVVC(dvvc.getMaDVVC())
                            .maCode(dvvc.getMaCode())
                            .tenDonVi(dvvc.getTenDonVi())
                            .maVanDon(v.getMaVanDon())
                            .trangThaiDonHang(d.getTrangThaiDonHang())
                            .trangThaiThanhToan(d.getTrangThaiThanhToanShop())
                            .tongTien(d.getTongTienShopOrder())
                            .phiShip(d.getPhiShipCH())
                            .ngayCapNhat(d.getNgayCapNhat())
                            .ghiChu(d.getGhiChu())
                            .build();
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ShipmentDetailResponse> getAll(String maCode) {
        ShippingCarrier dvvc = donViResolver.require(maCode);
        return shipmentRepository.findAllByDonViVanChuyen_MaDVVCOrderByMaVanChuyenDesc(dvvc.getMaDVVC()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ShipmentDetailResponse getById(String maCode, Integer id) {
        ShippingCarrier dvvc = donViResolver.require(maCode);
        return shipmentRepository.findByMaVanChuyenAndDonViVanChuyen_MaDVVC(id, dvvc.getMaDVVC())
                .map(this::toResponse)
                .orElseThrow(() -> new BusinessException("Vận chuyển không tồn tại"));
    }

    private ShipmentDetailResponse toResponse(Shipment vc) {
        return ShipmentDetailResponse.from(vc, syncService.getMaxDeliveryAttempts());
    }

    private static ShipmentStatus parse(String value) {
        ShipmentStatus status = ShipmentStatus.fromName(value);
        if (status == null) {
            throw new BusinessException("Trạng thái giao hàng không hợp lệ: " + value);
        }
        return status;
    }
}
