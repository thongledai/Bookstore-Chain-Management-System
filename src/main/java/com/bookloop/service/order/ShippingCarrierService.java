package com.bookloop.service.order;

import com.bookloop.constant.shipping.CarrierStatus;
import com.bookloop.dto.shipping.ShippingCarrierResponse;
import com.bookloop.repository.shipping.ShippingCarrierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ShippingCarrierService {

    private final ShippingCarrierRepository shippingCarrierRepository;

    /** Hãng vận chuyển dùng chung cho cả sàn */
    @Transactional(readOnly = true)
    public List<ShippingCarrierResponse> getActiveCarriers() {
        return shippingCarrierRepository
                .findAllByTrangThaiOrderByTenDonViAsc(CarrierStatus.HOAT_DONG.name())
                .stream()
                .map(c -> ShippingCarrierResponse.builder()
                        .maDVVC(c.getMaDVVC())
                        .maCode(c.getMaCode())
                        .tenDonVi(c.getTenDonVi())
                        .phiVanChuyen(c.getPhiVanChuyen())
                        .build())
                .toList();
    }
}
