package com.bookloop.controller.cart;

import com.bookloop.constant.auth.Role;
import com.bookloop.filter.auth.JwtAuthenticationFilter.AuthenticatedUserDetails;
import com.bookloop.dto.common.ApiResponse;
import com.bookloop.dto.cart.AddCartItemRequest;
import com.bookloop.dto.cart.CartResponse;
import com.bookloop.dto.cart.UpdateCartItemRequest;
import com.bookloop.service.cart.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public ResponseEntity<ApiResponse<CartResponse>> getCart() {

        Integer maND = getCustomerUserId();

        return ResponseEntity.ok(
                ApiResponse.success(cartService.getCart(maND))
        );
    }

    @PostMapping("/items")
    public ResponseEntity<ApiResponse<CartResponse>> addItem(
            @Valid @RequestBody AddCartItemRequest request
    ) {

        Integer maND = getCustomerUserId();

        return ResponseEntity.ok(
                ok(
                        "Đã thêm sách vào giỏ hàng",
                        cartService.addItem(maND, request)
                )
        );
    }

    @PutMapping("/items/{maCTGioHang}")
    public ResponseEntity<ApiResponse<CartResponse>> updateItem(
            @PathVariable Integer maCTGioHang,
            @Valid @RequestBody UpdateCartItemRequest request
    ) {

        Integer maND = getCustomerUserId();

        return ResponseEntity.ok(
                ok(
                        "Đã cập nhật số lượng",
                        cartService.updateItem(maND, maCTGioHang, request)
                )
        );
    }

    @DeleteMapping("/items/{maCTGioHang}")
    public ResponseEntity<ApiResponse<CartResponse>> removeItem(
            @PathVariable Integer maCTGioHang
    ) {

        Integer maND = getCustomerUserId();

        return ResponseEntity.ok(
                ok(
                        "Đã xóa sách khỏi giỏ hàng",
                        cartService.removeItem(maND, maCTGioHang)
                )
        );
    }

    @DeleteMapping
    public ResponseEntity<ApiResponse<CartResponse>> clearCart() {

        Integer maND = getCustomerUserId();

        return ResponseEntity.ok(
                ok(
                        "Đã xóa toàn bộ giỏ hàng",
                        cartService.clearCart(maND)
                )
        );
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
                    "Chỉ khách hàng mới sử dụng được giỏ hàng"
            );
        }

        return user.maND();
    }

    private <T> ApiResponse<T> ok(String message, T data) {
        return ApiResponse.<T>builder()
                .code(200)
                .message(message)
                .data(data)
                .build();
    }
}
