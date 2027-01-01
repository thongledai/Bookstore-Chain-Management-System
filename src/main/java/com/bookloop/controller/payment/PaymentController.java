package com.bookloop.controller.payment;

import com.bookloop.constant.auth.Role;
import com.bookloop.dto.common.ApiResponse;
import com.bookloop.dto.order.CreateOrderRequest;
import com.bookloop.dto.payment.PaymentConfigResponse;
import com.bookloop.dto.payment.PaymentSessionResponse;
import com.bookloop.dto.payment.BankAccountRequest;
import com.bookloop.dto.payment.TransferRequestResponse;
import com.bookloop.filter.auth.JwtAuthenticationFilter.AuthenticatedUserDetails;
import com.bookloop.service.payment.TransferService;
import com.bookloop.service.payment.OrderRefundAccountService;
import com.bookloop.service.payment.PaymentSessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;


import java.util.List;
import java.util.Map;

/** Phần chuyển khoản của khách: phiên thanh toán và tiền hoàn */
@RestController
@RequestMapping("/api/payment")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentSessionService paymentSessionService;
    private final TransferService transferService;
    private final OrderRefundAccountService orderRefundAccountService;

    @GetMapping("/config")
    public ResponseEntity<ApiResponse<PaymentConfigResponse>> config() {
        return ResponseEntity.ok(ApiResponse.success(paymentSessionService.getConfig()));
    }

    /** Nhận y như lúc đặt hàng, nhưng tiền về mới tạo đơn */
    @PostMapping("/sessions")
    public ResponseEntity<ApiResponse<PaymentSessionResponse>> createSession(
            @Valid @RequestBody CreateOrderRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success(paymentSessionService.createSession(maNDKhachHang(), request)));
    }

    @GetMapping("/sessions/{maPhien}")
    public ResponseEntity<ApiResponse<PaymentSessionResponse>> getSession(@PathVariable Integer maPhien) {
        return ResponseEntity.ok(ApiResponse.success(paymentSessionService.getSession(maNDKhachHang(), maPhien)));
    }

    @DeleteMapping("/sessions/{maPhien}")
    public ResponseEntity<ApiResponse<PaymentSessionResponse>> cancelSession(@PathVariable Integer maPhien) {
        return ResponseEntity.ok(ApiResponse.success(paymentSessionService.cancelSession(maNDKhachHang(), maPhien)));
    }

    @GetMapping("/refunds")
    public ResponseEntity<ApiResponse<List<TransferRequestResponse>>> myRefunds() {
        return ResponseEntity.ok(ApiResponse.success(transferService.myRefunds(maNDKhachHang())));
    }

    @PutMapping("/refunds/{maYeuCau}/account")
    public ResponseEntity<ApiResponse<TransferRequestResponse>> submitRefundAccount(
            @PathVariable Integer maYeuCau,
            @Valid @RequestBody BankAccountRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                transferService.submitRefundAccount(maNDKhachHang(), maYeuCau, request)
        ));
    }

    /** Cho hộp thoại hủy đơn: tài khoản khách đã dùng để chuyển và tài khoản muốn nhận lại */
    @GetMapping("/orders/{maDH}/refund-account")
    public ResponseEntity<ApiResponse<OrderRefundAccountService.ThongTin>> taiKhoanHoanCuaDon(@PathVariable Integer maDH) {
        return ResponseEntity.ok(ApiResponse.success(orderRefundAccountService.thongTin(maNDKhachHang(), maDH)));
    }

    /** Lưu tài khoản nhận lại tiền, gọi trước khi hủy đơn */
    @PutMapping("/orders/{maDH}/refund-account")
    public ResponseEntity<ApiResponse<OrderRefundAccountService.ThongTin>> luuTaiKhoanHoanCuaDon(
            @PathVariable Integer maDH,
            @Valid @RequestBody BankAccountRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success(orderRefundAccountService.persist(maNDKhachHang(), maDH, request)));
    }

    private Integer maNDKhachHang() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !(authentication.getDetails() instanceof AuthenticatedUserDetails user)) {
            throw new IllegalStateException("Thông tin xác thực không hợp lệ");
        }
        if (!Role.KHACH_HANG.name().equals(user.vaiTro())) {
            throw new AccessDeniedException("Chỉ khách hàng mới dùng được chức năng thanh toán");
        }
        return user.maND();
    }
}
