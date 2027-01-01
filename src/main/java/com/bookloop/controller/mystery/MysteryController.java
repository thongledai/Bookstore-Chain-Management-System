package com.bookloop.controller.mystery;

import com.bookloop.dto.payment.VoucherOptionResponse;
import com.bookloop.service.membership.MemberBenefitService;
import java.util.List;
import com.bookloop.constant.auth.Role;
import com.bookloop.dto.common.ApiResponse;
import com.bookloop.dto.mystery.MysteryOptionsResponse;
import com.bookloop.dto.mystery.MysteryOrderRequest;
import com.bookloop.dto.order.OrderResponse;
import com.bookloop.dto.payment.PaymentSessionResponse;
import com.bookloop.filter.auth.JwtAuthenticationFilter.AuthenticatedUserDetails;
import com.bookloop.security.store.StoreAccess;
import com.bookloop.service.mystery.MysteryOrderService;
import com.bookloop.service.payment.PaymentSessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mystery")
@RequiredArgsConstructor
public class MysteryController {

    private final MysteryOrderService orderService;
    private final PaymentSessionService paymentSessionService;
    private final StoreAccess storeAccess;
    private final MemberBenefitService memberBenefitService;

    @GetMapping("/options")
    public ApiResponse<MysteryOptionsResponse> options() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean khach = authentication != null
                && authentication.getDetails() instanceof AuthenticatedUserDetails user
                && Role.KHACH_HANG.name().equals(user.vaiTro());
        return ApiResponse.success(orderService.options(khach ? storeAccess.requireCustomer() : null));
    }

    @GetMapping("/vouchers")
    public ApiResponse<List<VoucherOptionResponse>> vouchers() {
        Integer maND = storeAccess.requireCustomer();
        memberBenefitService.issue(maND);
        return ApiResponse.success(orderService.shippingVouchers(maND));
    }

    @PostMapping("/orders")
    public ApiResponse<OrderResponse> order(@Valid @RequestBody MysteryOrderRequest request) {
        return ApiResponse.success(orderService.createCod(storeAccess.requireCustomer(), request));
    }

    @PostMapping("/sessions")
    public ApiResponse<PaymentSessionResponse> pay(@Valid @RequestBody MysteryOrderRequest request) {
        return ApiResponse.success(paymentSessionService.createMysterySession(storeAccess.requireCustomer(), request));
    }

    @PostMapping("/orders/{maDHCH}/open")
    public ApiResponse<OrderResponse> open(@PathVariable("maDHCH") Integer maDHCH) {
        return ApiResponse.success(orderService.open(storeAccess.requireCustomer(), maDHCH));
    }
}
