package com.bookloop.controller.order;

import com.bookloop.service.order.ReturnService;
import com.bookloop.dto.common.ApiResponse;
import com.bookloop.dto.order.CancelOrderRequest;
import com.bookloop.dto.order.SellerOrderResponse;
import com.bookloop.dto.order.StoreOrderProductOption;
import com.bookloop.security.store.StoreAccess;
import com.bookloop.service.order.StoreOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/store/orders")
@RequiredArgsConstructor
public class StoreOrderController {

    private final StoreOrderService storeOrderService;
    private final StoreAccess storeAccess;
    private final ReturnService returnService;

    @GetMapping
    public ApiResponse<List<SellerOrderResponse>> getMyStoreOrders(
            @RequestParam(required = false) String trangThai,
            @RequestParam(required = false) String maDonHang,
            @RequestParam(required = false) Integer maSach,
            @RequestParam(required = false) String danhGia
    ) {
        Integer maND = storeAccess.requireOwner();
        return ApiResponse.success(storeOrderService.getMyStoreOrders(maND, trangThai, maDonHang, maSach, danhGia));
    }

    @GetMapping("/products")
    public ApiResponse<List<StoreOrderProductOption>> getOrderedProducts() {
        Integer maND = storeAccess.requireOwner();
        return ApiResponse.success(storeOrderService.getMyStoreOrderProducts(maND));
    }

    @PostMapping("/{maDHCH}/confirm")
    public ApiResponse<SellerOrderResponse> confirm(@PathVariable Integer maDHCH) {
        Integer maND = storeAccess.requireOwner();
        return ApiResponse.success(storeOrderService.confirmOrder(maND, maDHCH));
    }

    @PostMapping("/{maDHCH}/cancel")
    public ApiResponse<SellerOrderResponse> cancel(
            @PathVariable Integer maDHCH, @Valid @RequestBody CancelOrderRequest request) {
        Integer maND = storeAccess.requireOwner();
        return ApiResponse.success(storeOrderService.cancelOrder(maND, maDHCH, request.lyDo()));
    }

    @PostMapping("/{maDHCH}/cancel-request/approve")
    public ApiResponse<SellerOrderResponse> approveCancelRequest(@PathVariable Integer maDHCH) {
        Integer maND = storeAccess.requireOwner();
        return ApiResponse.success(storeOrderService.approveCancelRequest(maND, maDHCH));
    }

    @PostMapping("/{maDHCH}/cancel-request/reject")
    public ApiResponse<SellerOrderResponse> rejectCancelRequest(
            @PathVariable Integer maDHCH, @Valid @RequestBody CancelOrderRequest request) {
        Integer maND = storeAccess.requireOwner();
        return ApiResponse.success(storeOrderService.rejectCancelRequest(maND, maDHCH, request.lyDo()));
    }

    // ---------------- Trả hàng ----------------

    @PostMapping("/{maDHCH}/return/accept")
    public ApiResponse<SellerOrderResponse> acceptReturn(@PathVariable Integer maDHCH) {
        Integer maND = storeAccess.requireOwner();
        returnService.storeAccept(maND, maDHCH);
        return ApiResponse.success(storeOrderService.getMyStoreOrder(maND, maDHCH));
    }

    @PostMapping("/{maDHCH}/return/reject")
    public ApiResponse<SellerOrderResponse> rejectReturn(
            @PathVariable Integer maDHCH, @Valid @RequestBody CancelOrderRequest request) {
        Integer maND = storeAccess.requireOwner();
        returnService.storeReject(maND, maDHCH, CancelOrderRequest.normalize(request.lyDo()));
        return ApiResponse.success(storeOrderService.getMyStoreOrder(maND, maDHCH));
    }

    @PostMapping("/{maDHCH}/return/received")
    public ApiResponse<SellerOrderResponse> returnReceived(@PathVariable Integer maDHCH) {
        Integer maND = storeAccess.requireOwner();
        returnService.storeReceived(maND, maDHCH);
        return ApiResponse.success(storeOrderService.getMyStoreOrder(maND, maDHCH));
    }
}
