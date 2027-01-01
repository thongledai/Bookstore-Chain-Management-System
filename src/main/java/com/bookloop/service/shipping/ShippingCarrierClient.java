package com.bookloop.service.shipping;

import com.bookloop.entity.shipping.Shipment;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

/** Mỗi kiểu kết nối với hãng viết một class theo interface này. Mình luôn là bên gọi, không nhận webhook. */
public interface ShippingCarrierClient {

    /** Giao đơn cho hãng, nhận lại mã vận đơn */
    CarrierShipment createShipment(CarrierShipmentRequest request);

    /** Rỗng là hãng chưa có gì mới */
    Optional<CarrierTracking> track(Shipment shipment);

    record CarrierShipmentRequest(
            String maCode,
            Integer maDHCH,
            String tenNguoiNhan,
            String soDienThoaiNhan,
            String diaChiGiao,
            /** Hãng phải thu hộ bao nhiêu (COD) */
            BigDecimal tienThuHo,
            String ghiChu
    ) {}

    record CarrierShipment(String maVanDon) {}

    record CarrierTracking(String trangThaiGoc, String ghiChu, LocalDateTime thoiGian) {}
}
