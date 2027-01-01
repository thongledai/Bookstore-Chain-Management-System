package com.bookloop.controller.order;

import com.bookloop.dto.common.ApiResponse;
import com.bookloop.dto.shipping.ShippingCarrierResponse;
import com.bookloop.service.order.ShippingCarrierService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/shipping-carriers")
@RequiredArgsConstructor
public class ShippingCarrierController {

    private final ShippingCarrierService shippingCarrierService;

    @GetMapping
    public ApiResponse<List<ShippingCarrierResponse>> getCarriers() {
        return ApiResponse.success(shippingCarrierService.getActiveCarriers());
    }
}
