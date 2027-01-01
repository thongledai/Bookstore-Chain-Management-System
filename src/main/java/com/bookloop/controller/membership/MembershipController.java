package com.bookloop.controller.membership;

import com.bookloop.dto.common.ApiResponse;
import com.bookloop.dto.membership.BirthdayGiftRequest;
import com.bookloop.dto.membership.BirthdayRequest;
import com.bookloop.dto.membership.GiftAddressRequest;
import com.bookloop.dto.membership.HoldResponse;
import com.bookloop.dto.membership.MembershipPlansResponse;
import com.bookloop.dto.membership.MembershipStateResponse;
import com.bookloop.dto.membership.PurchasePlanRequest;
import com.bookloop.dto.payment.PaymentSessionResponse;
import com.bookloop.security.store.StoreAccess;
import com.bookloop.service.membership.BookHoldService;
import com.bookloop.service.membership.MemberBenefitService;
import com.bookloop.service.membership.MemberGiftService;
import com.bookloop.service.membership.MembershipViewService;
import com.bookloop.service.payment.PaymentSessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/membership")
@RequiredArgsConstructor
public class MembershipController {

    private final MembershipViewService viewService;
    private final MemberBenefitService benefitService;
    private final MemberGiftService giftService;
    private final BookHoldService holdService;
    private final PaymentSessionService paymentSessionService;
    private final StoreAccess storeAccess;

    @GetMapping("/plans")
    public ApiResponse<MembershipPlansResponse> plans() {
        return ApiResponse.success(viewService.plans());
    }

    @GetMapping
    public ApiResponse<MembershipStateResponse> state() {
        return current(storeAccess.requireCustomer());
    }

    @PostMapping("/purchase")
    public ApiResponse<PaymentSessionResponse> purchase(@Valid @RequestBody PurchasePlanRequest request) {
        return ApiResponse.success(
                paymentSessionService.createMembershipSession(storeAccess.requireCustomer(), request.maGoi()));
    }

    @PutMapping("/birthday")
    public ApiResponse<MembershipStateResponse> saveBirthday(@Valid @RequestBody BirthdayRequest request) {
        Integer maND = storeAccess.requireCustomer();
        giftService.saveBirthday(maND, request.ngaySinh());
        return current(maND);
    }

    @PostMapping("/birthday-gift")
    public ApiResponse<MembershipStateResponse> claimBirthday(@Valid @RequestBody BirthdayGiftRequest request) {
        Integer maND = storeAccess.requireCustomer();
        giftService.claimBirthday(maND, request.loai(), request.maDiaChi());
        return current(maND);
    }

    @PutMapping("/gifts/{maQua}/address")
    public ApiResponse<MembershipStateResponse> confirmAddress(
            @PathVariable("maQua") Integer maQua, @Valid @RequestBody GiftAddressRequest request) {
        Integer maND = storeAccess.requireCustomer();
        giftService.confirmAddress(maND, maQua, request.maDiaChi());
        return current(maND);
    }

    @GetMapping("/holds/{maSach}")
    public ApiResponse<HoldResponse> hold(@PathVariable("maSach") Integer maSach) {
        return ApiResponse.success(holdService.state(storeAccess.requireCustomer(), maSach));
    }

    @PostMapping("/holds/{maSach}")
    public ApiResponse<HoldResponse> registerHold(@PathVariable("maSach") Integer maSach) {
        return ApiResponse.success(holdService.register(storeAccess.requireCustomer(), maSach));
    }

    @DeleteMapping("/holds/{maSach}")
    public ApiResponse<HoldResponse> cancelHold(@PathVariable("maSach") Integer maSach) {
        return ApiResponse.success(holdService.cancel(storeAccess.requireCustomer(), maSach));
    }

    private ApiResponse<MembershipStateResponse> current(Integer maND) {
        benefitService.issue(maND);
        giftService.sync(maND);
        return ApiResponse.success(viewService.state(maND));
    }
}
