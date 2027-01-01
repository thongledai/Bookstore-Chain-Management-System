package com.bookloop.controller.shipping;

import com.bookloop.dto.common.ApiResponse;
import com.bookloop.dto.shipping.CarrierResponse;
import com.bookloop.security.shipping.CarrierAccess;
import com.bookloop.service.shipping.ShipmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Cho trang /shipping biết tài khoản đang đăng nhập thuộc hãng nào. */
@RestController
@RequiredArgsConstructor
public class CarrierProfileController {

    private final CarrierAccess carrierAccess;
    private final ShipmentService shipmentService;

    @GetMapping("/api/shipping-profile")
    public ApiResponse<CarrierResponse> me() {
        return ApiResponse.success(shipmentService.getCarrier(carrierAccess.myCarrierCode()));
    }
}
