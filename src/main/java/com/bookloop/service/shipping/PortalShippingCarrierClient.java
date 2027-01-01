package com.bookloop.service.shipping;

import com.bookloop.entity.shipping.Shipment;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Hãng làm việc trên trang /shipping/{maCode} ({@code shipping.sync.provider=portal}).
 * Cửa hàng xác nhận thì mình tự cấp mã vận đơn, sau đó chờ hãng cập nhật nên không có gì để tra.
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "shipping.sync.provider", havingValue = "portal")
public class PortalShippingCarrierClient implements ShippingCarrierClient {

    private final TrackingCodeGenerator codeGenerator;

    @Override
    public CarrierShipment createShipment(CarrierShipmentRequest request) {
        return new CarrierShipment(codeGenerator.generate(request.maCode(), request.maDHCH()));
    }

    @Override
    public Optional<CarrierTracking> track(Shipment shipment) {
        return Optional.empty();
    }
}
