package com.bookloop.service.shipping;

import com.bookloop.service.order.OrderRealtimeService;
import com.bookloop.config.shipping.ShippingProperties;
import com.bookloop.constant.shipping.ShipmentStatus;
import com.bookloop.entity.order.StoreOrder;
import com.bookloop.entity.shipping.ShipmentHistory;
import com.bookloop.entity.shipping.Shipment;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.order.StoreOrderRepository;
import com.bookloop.repository.shipping.ShipmentHistoryRepository;
import com.bookloop.repository.shipping.ShipmentRepository;
import com.bookloop.service.order.OrderSettlementService;
import com.bookloop.service.notification.BusinessNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Trạng thái giao hàng đổi ở đâu thì cũng về đây:
 * - hỏi API của hãng: {@link #applyCarrierUpdate}
 * - hãng tự bấm trên trang: {@link #applyPartnerUpdate}
 *
 * Giao hỏng thì hãng chuyển lại DANG_GIAO để giao tiếp. Hỏng đủ {@code shipping.max-delivery-attempts} lần
 * (mặc định 3) thì tự sang DA_HOAN_TRA và trả kho, hãng không tự báo hoàn trả được.
 * Gửi trùng hay gửi trễ cũng không làm đơn lùi lại hay tính tiền hai lần.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ShipmentSyncService {

    public static final String SOURCE_POLLING = "POLLING";
    public static final String SOURCE_SYSTEM = "HE_THONG";
    /** Hãng cập nhật trên trang /shipping/{maCode} */
    public static final String SOURCE_PARTNER = "DOI_TAC";

    public enum SyncResult {
        APPLIED, NO_CHANGE, IGNORED_UNKNOWN_STATUS, IGNORED_INVALID_TRANSITION, NOT_FOUND
    }

    public record CarrierUpdate(
            String maVanDon, String trangThaiGoc, String ghiChu, LocalDateTime thoiGian, String nguon
    ) {}

    private final ShipmentRepository shipmentRepository;
    private final StoreOrderRepository storeOrderRepository;
    private final ShipmentHistoryRepository shipmentHistoryRepository;
    private final CarrierStatusMapper statusMapper;
    private final OrderSettlementService settlementService;
    private final ShippingProperties properties;
    private final BusinessNotificationService businessNotificationService;
    private final OrderRealtimeService orderRealtimeService;

    /** @param expectedMaCode vận đơn phải của hãng này, null là khỏi kiểm */
    @Transactional
    public SyncResult applyCarrierUpdate(String expectedMaCode, CarrierUpdate update) {
        if (update.maVanDon() == null || update.maVanDon().isBlank()) {
            return SyncResult.NOT_FOUND;
        }

        Optional<Integer> maDHCH = shipmentRepository.findMaDHCHByMaVanDon(update.maVanDon().trim());
        if (maDHCH.isEmpty()) {
            return SyncResult.NOT_FOUND;
        }

        // Lúc nào cũng khóa đơn trước rồi mới đọc vận đơn
        StoreOrder order = storeOrderRepository.findByIdForUpdate(maDHCH.get()).orElse(null);
        Shipment vanChuyen = order == null ? null
                : shipmentRepository.findByDonHangCuaHang_MaDHCH(order.getMaDHCH()).orElse(null);
        if (vanChuyen == null) {
            return SyncResult.NOT_FOUND;
        }

        String ownerCode = vanChuyen.getDonViVanChuyen().getMaCode();
        if (expectedMaCode != null && !expectedMaCode.trim().equalsIgnoreCase(ownerCode)) {
            return SyncResult.NOT_FOUND;
        }

        Optional<ShipmentStatus> mapped = statusMapper.map(ownerCode, update.trangThaiGoc());
        if (mapped.isEmpty()) {
            log.warn("Bỏ qua trạng thái không nhận diện '{}' của vận đơn {} ({})",
                    update.trangThaiGoc(), update.maVanDon(), ownerCode);
            return SyncResult.IGNORED_UNKNOWN_STATUS;
        }

        ShipmentStatus current = ShipmentStatus.fromName(vanChuyen.getTrangThaiVanChuyen());
        ShipmentStatus next = mapped.get();

        if (current == next) {
            return SyncResult.NO_CHANGE;
        }
        if (current == null || !current.canMoveTo(next)) {
            log.info("Bỏ qua chuyển trạng thái không hợp lệ {} -> {} của vận đơn {}",
                    current, next, update.maVanDon());
            return SyncResult.IGNORED_INVALID_TRANSITION;
        }

        transition(order, vanChuyen, next, update.trangThaiGoc(), update.ghiChu(), update.thoiGian(), update.nguon());
        return SyncResult.APPLIED;
    }

    /**
     * Hãng tự bấm trên trang. Bên gọi API thì kết quả lạ cứ bỏ qua, còn ở đây có người bấm nên sai bước là báo lỗi.
     *
     * @param maDHCH đơn của vận đơn, bên gọi đã kiểm đúng hãng rồi
     */
    @Transactional
    public Shipment applyPartnerUpdate(Integer maDHCH, ShipmentStatus next, String ghiChu) {
        // Khóa đơn trước, giống applyCarrierUpdate
        StoreOrder order = storeOrderRepository.findByIdForUpdate(maDHCH)
                .orElseThrow(() -> new BusinessException("Đơn hàng không tồn tại"));
        Shipment vanChuyen = shipmentRepository.findByDonHangCuaHang_MaDHCH(maDHCH)
                .orElseThrow(() -> new BusinessException("Vận chuyển không tồn tại"));

        ShipmentStatus current = ShipmentStatus.fromName(vanChuyen.getTrangThaiVanChuyen());
        if (current == null) {
            throw new BusinessException("Trạng thái hiện tại của vận đơn không hợp lệ");
        }
        if (current == next) {
            throw new BusinessException("Vận đơn đang ở trạng thái \"" + next.getDisplayName() + "\"");
        }
        if (!current.canMoveTo(next)) {
            throw new BusinessException("Không thể chuyển từ \"" + current.getDisplayName()
                    + "\" sang \"" + next.getDisplayName() + "\"");
        }

        transition(order, vanChuyen, next, null, ghiChu, null, SOURCE_PARTNER);
        return vanChuyen;
    }

    /** Hỏng đủ số này thì tự hoàn hàng */
    public int getMaxDeliveryAttempts() {
        return Math.max(1, properties.getMaxDeliveryAttempts());
    }

    /** Đổi trạng thái, hỏng đủ số lần thì chuyển luôn sang hoàn hàng */
    private void transition(
            StoreOrder order, Shipment vanChuyen, ShipmentStatus next,
            String trangThaiGoc, String ghiChu, LocalDateTime thoiGian, String nguon
    ) {
        ShipmentStatus current = ShipmentStatus.fromName(vanChuyen.getTrangThaiVanChuyen());
        int max = getMaxDeliveryAttempts();

        // Giao lại mà hãng không ghi chú thì tự ghi là lần thứ mấy
        String note = ghiChu;
        if (current == ShipmentStatus.GIAO_THAT_BAI && next == ShipmentStatus.DANG_GIAO
                && (note == null || note.isBlank())) {
            note = "Giao lại lần " + (nz(vanChuyen.getSoLanGiaoThatBai()) + 1) + "/" + max;
        }

        moveTo(order, vanChuyen, next, trangThaiGoc, note, thoiGian, nguon);

        if (next == ShipmentStatus.GIAO_THAT_BAI && nz(vanChuyen.getSoLanGiaoThatBai()) >= max) {
            moveTo(order, vanChuyen, ShipmentStatus.DA_HOAN_TRA, null,
                    "Giao thất bại " + vanChuyen.getSoLanGiaoThatBai() + " lần, tự động hoàn hàng về cửa hàng",
                    null, SOURCE_SYSTEM);
        }
    }

    private void moveTo(
            StoreOrder order, Shipment vanChuyen, ShipmentStatus next,
            String trangThaiGoc, String ghiChu, LocalDateTime thoiGian, String nguon
    ) {
        String note = trim(ghiChu, 1000);
        ShipmentStatus previous = ShipmentStatus.fromName(vanChuyen.getTrangThaiVanChuyen());

        vanChuyen.setTrangThaiVanChuyen(next.name());
        if (note != null) {
            vanChuyen.setGhiChuGiaoHang(note);
        }
        if (next == ShipmentStatus.GIAO_THAT_BAI) {
            vanChuyen.setSoLanGiaoThatBai(nz(vanChuyen.getSoLanGiaoThatBai()) + 1);
        }
        shipmentRepository.save(vanChuyen);

        order.setTrangThaiDonHang(next.toOrderStatus().name());
        storeOrderRepository.save(order);
        businessNotificationService.orderShippingStatusChanged(order, notificationStatusName(previous, next, vanChuyen));
        orderRealtimeService.notifyChanged(order);

        shipmentHistoryRepository.save(ShipmentHistory.builder()
                .vanChuyen(vanChuyen)
                .trangThai(next.name())
                .trangThaiGoc(trim(trangThaiGoc, 100))
                .ghiChu(note)
                .nguon(nguon == null ? SOURCE_SYSTEM : nguon)
                .thoiGian(thoiGian)
                .build());

        if (next == ShipmentStatus.DA_GIAO) {
            settlementService.settleDelivered(order, vanChuyen.getMaVanDon());
        } else if (next == ShipmentStatus.DA_HOAN_TRA) {
            settlementService.settleReturned(order);
        }
    }

    /** Tên trạng thái báo cho khách, có kèm lần giao thứ mấy */
    private String notificationStatusName(ShipmentStatus previous, ShipmentStatus next, Shipment vanChuyen) {
        int max = getMaxDeliveryAttempts();
        int fails = nz(vanChuyen.getSoLanGiaoThatBai());
        if (next == ShipmentStatus.GIAO_THAT_BAI) {
            return next.getDisplayName() + " (lần " + fails + "/" + max + ")";
        }
        if (next == ShipmentStatus.DANG_GIAO && previous == ShipmentStatus.GIAO_THAT_BAI) {
            return "Giao lại (lần " + (fails + 1) + "/" + max + ")";
        }
        if (next == ShipmentStatus.DA_HOAN_TRA && fails >= max) {
            return next.getDisplayName() + " (giao thất bại " + fails + " lần)";
        }
        return next.getDisplayName();
    }

    private static String trim(String value, int max) {
        if (value == null) {
            return null;
        }
        String t = value.trim();
        if (t.isEmpty()) {
            return null;
        }
        return t.length() > max ? t.substring(0, max) : t;
    }

    private static int nz(Integer v) {
        return v == null ? 0 : v;
    }
}
