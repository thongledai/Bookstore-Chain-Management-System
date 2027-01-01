package com.bookloop.service.shipping;

import com.bookloop.config.shipping.ShippingProperties;
import com.bookloop.constant.shipping.ShipmentStatus;
import com.bookloop.entity.shipping.Shipment;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.shipping.ShipmentRepository;
import com.bookloop.service.shipping.ShipmentSyncService.CarrierUpdate;
import com.bookloop.service.shipping.ShipmentSyncService.SyncResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Tự gọi API của hãng để lấy trạng thái.
 * Cố ý không mở transaction, gọi mạng lâu mà giữ khóa database thì kẹt. Ghi dữ liệu thì để {@link
 * ShipmentSyncService#applyCarrierUpdate}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ShipmentTrackingService {

    private static final List<String> FINAL_STATUSES = Arrays.stream(ShipmentStatus.values())
            .filter(ShipmentStatus::isFinal)
            .map(Enum::name)
            .toList();

    private final ShipmentRepository shipmentRepository;
    private final ShippingCarrierClient carrierClient;
    private final ShipmentSyncService syncService;
    private final ShippingProperties properties;

    public SyncResult pullLatest(Integer maDHCH) {
        Shipment vanChuyen = shipmentRepository.findWithCarrierByMaDHCH(maDHCH)
                .orElseThrow(() -> new BusinessException(
                        "Đơn hàng chưa được chuyển cho đơn vị vận chuyển"));
        return pull(vanChuyen);
    }

    /** Trả về số vận đơn có thay đổi */
    public int pollActiveShipments() {
        int batchSize = Math.max(1, properties.getSync().getBatchSize());
        int changed = 0;
        int afterId = 0;

        while (true) {
            List<Shipment> batch = shipmentRepository
                    .findActiveAfter(FINAL_STATUSES, afterId, PageRequest.of(0, batchSize));
            if (batch.isEmpty()) {
                return changed;
            }
            for (Shipment vanChuyen : batch) {
                afterId = vanChuyen.getMaVanChuyen();
                try {
                    if (pull(vanChuyen) == SyncResult.APPLIED) {
                        changed++;
                    }
                } catch (RuntimeException ex) {
                    // Một vận đơn lỗi thì bỏ qua, làm tiếp cái khác
                    log.warn("Không đồng bộ được vận đơn {}: {}", vanChuyen.getMaVanDon(), ex.getMessage());
                }
            }
        }
    }

    private SyncResult pull(Shipment vanChuyen) {
        ShipmentStatus current = ShipmentStatus.fromName(vanChuyen.getTrangThaiVanChuyen());
        if (current == null || current.isFinal()) {
            return SyncResult.NO_CHANGE;
        }

        Optional<ShippingCarrierClient.CarrierTracking> tracking = carrierClient.track(vanChuyen);
        if (tracking.isEmpty()) {
            return SyncResult.NO_CHANGE;
        }

        ShippingCarrierClient.CarrierTracking t = tracking.get();
        return syncService.applyCarrierUpdate(
                vanChuyen.getDonViVanChuyen().getMaCode(),
                new CarrierUpdate(vanChuyen.getMaVanDon(), t.trangThaiGoc(), t.ghiChu(), t.thoiGian(),
                        ShipmentSyncService.SOURCE_POLLING));
    }
}
