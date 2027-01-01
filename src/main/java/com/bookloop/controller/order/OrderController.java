package com.bookloop.controller.order;

import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.MediaType;
import com.bookloop.service.media.ImageUploadService;
import com.bookloop.service.order.ReturnService;
import com.bookloop.dto.order.ReturnRequestDto.TomTat;
import com.bookloop.dto.order.ReturnRequestDto.TaoYeuCau;
import com.bookloop.dto.order.ReturnRequestDto.NoiDung;
import com.bookloop.dto.order.ReturnRequestDto.AnhDaTai;
import com.bookloop.constant.auth.Role;
import com.bookloop.dto.common.ApiResponse;
import com.bookloop.dto.order.CancelOrderRequest;
import com.bookloop.dto.order.CreateOrderRequest;
import com.bookloop.dto.order.OrderResponse;
import com.bookloop.filter.auth.JwtAuthenticationFilter.AuthenticatedUserDetails;
import com.bookloop.service.order.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final ReturnService returnService;
    private final ImageUploadService imageUploadService;

    @PostMapping
    public ResponseEntity<ApiResponse<OrderResponse>> createOrder(
            @Valid @RequestBody CreateOrderRequest request
    ) {
        Integer maND = getCustomerUserId();

        return ResponseEntity.ok(
                ApiResponse.<OrderResponse>builder()
                        .code(200)
                        .message("Đặt hàng thành công")
                        .data(orderService.createOrder(maND, request))
                        .build()
        );
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<OrderResponse>>> getMyOrders() {
        Integer maND = getCustomerUserId();

        return ResponseEntity.ok(
                ApiResponse.success(orderService.getMyOrders(maND))
        );
    }

    @GetMapping("/{maDH}")
    public ResponseEntity<ApiResponse<OrderResponse>> getMyOrder(
            @PathVariable Integer maDH
    ) {
        Integer maND = getCustomerUserId();

        return ResponseEntity.ok(
                ApiResponse.success(orderService.getMyOrder(maND, maDH))
        );
    }

    @PostMapping("/store-orders/{maDHCH}/cancel")
    public ResponseEntity<ApiResponse<OrderResponse>> cancelStoreOrder(
            @PathVariable Integer maDHCH,
            @Valid @RequestBody CancelOrderRequest request
    ) {
        Integer maND = getCustomerUserId();

        return ResponseEntity.ok(
                ApiResponse.success(orderService.cancelStoreOrder(maND, maDHCH, request.lyDo()))
        );
    }

    // ---------------- Trả hàng ----------------

    @PostMapping(value = "/returns/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<AnhDaTai>> uploadReturnImage(@RequestPart("file") MultipartFile file) {
        getCustomerUserId();
        return ResponseEntity.ok(ApiResponse.success(new AnhDaTai(imageUploadService.upload(file, "bookloop/returns"))));
    }

    @PostMapping("/store-orders/{maDHCH}/return")
    public ResponseEntity<ApiResponse<TomTat>> requestReturn(
            @PathVariable Integer maDHCH, @Valid @RequestBody TaoYeuCau request) {
        return ResponseEntity.ok(ApiResponse.success(
                returnService.request(getCustomerUserId(), maDHCH, request)));
    }

    @PostMapping("/store-orders/{maDHCH}/return/escalate")
    public ResponseEntity<ApiResponse<TomTat>> escalateReturn(
            @PathVariable Integer maDHCH, @Valid @RequestBody NoiDung request) {
        return ResponseEntity.ok(ApiResponse.success(
                returnService.escalate(getCustomerUserId(), maDHCH, request.noiDung())));
    }

    private Integer getCustomerUserId() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !(authentication.getDetails() instanceof AuthenticatedUserDetails user)) {
            throw new IllegalStateException("Thông tin xác thực không hợp lệ");
        }

        if (!Role.KHACH_HANG.name().equals(user.vaiTro())) {
            throw new AccessDeniedException(
                    "Chỉ khách hàng mới được đặt hàng"
            );
        }

        return user.maND();
    }
}
