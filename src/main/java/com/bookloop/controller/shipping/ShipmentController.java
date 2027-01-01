package com.bookloop.controller.shipping;

import com.bookloop.security.shipping.CarrierAccess;
import com.bookloop.dto.common.ApiResponse;
import com.bookloop.dto.shipping.UpdateShipmentRequest;
import com.bookloop.dto.shipping.CarrierResponse;
import com.bookloop.dto.shipping.AcceptShipmentRequest;
import com.bookloop.dto.shipping.ShipmentDetailResponse;
import com.bookloop.dto.shipping.ShipmentRequestResponse;
import com.bookloop.service.shipping.ShipmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * API cho đơn vị vận chuyển. Phải đăng nhập bằng tài khoản DON_VI_VAN_CHUYEN gắn với đúng hãng trên URL. Mỗi hãng có bộ API riêng theo mã:
 *   /api/shipping/GHN/...   /api/shipping/JT/...
 * Thêm hãng mới (qua /api/management/shipping-carriers) là có ngay bộ API này, không phải sửa code.
 */
@RestController
@RequestMapping("/api/shipping/{maCode}")
@RequiredArgsConstructor
public class ShipmentController {
    private final ShipmentService shipmentService;
    private final CarrierAccess carrierAccess;

    @GetMapping
    public ResponseEntity<ApiResponse<CarrierResponse>> getCarrier(@PathVariable String maCode) {
        carrierAccess.requireCarrier(maCode);
        return ResponseEntity.ok(ApiResponse.success(shipmentService.getCarrier(maCode)));
    }

    // ===== 1. Tiếp nhận yêu cầu vận chuyển =====

    @GetMapping("/requests/pending")
    public ResponseEntity<ApiResponse<List<ShipmentRequestResponse>>> getPendingRequests(@PathVariable String maCode) {
        carrierAccess.requireCarrier(maCode);
        return ResponseEntity.ok(ApiResponse.success(shipmentService.getPendingRequests(maCode)));
    }

    @PostMapping("/requests")
    public ResponseEntity<ApiResponse<ShipmentDetailResponse>> acceptShipment(
            @PathVariable String maCode,
            @Valid @RequestBody AcceptShipmentRequest request) {
        carrierAccess.requireCarrier(maCode);
        return ResponseEntity.ok(ApiResponse.success(shipmentService.acceptShipment(maCode, request)));
    }

    // ===== 2. Cập nhật trạng thái vận chuyển và kết quả giao hàng, hoàn trả =====

    @GetMapping("/requests")
    public ResponseEntity<ApiResponse<List<ShipmentDetailResponse>>> getAll(@PathVariable String maCode) {
        carrierAccess.requireCarrier(maCode);
        return ResponseEntity.ok(ApiResponse.success(shipmentService.getAll(maCode)));
    }

    @GetMapping("/requests/{id}")
    public ResponseEntity<ApiResponse<ShipmentDetailResponse>> getById(
            @PathVariable String maCode,
            @PathVariable Integer id) {
        carrierAccess.requireCarrier(maCode);
        return ResponseEntity.ok(ApiResponse.success(shipmentService.getById(maCode, id)));
    }

    @PatchMapping("/requests/{id}/status")
    public ResponseEntity<ApiResponse<ShipmentDetailResponse>> updateStatus(
            @PathVariable String maCode,
            @PathVariable Integer id,
            @Valid @RequestBody UpdateShipmentRequest request) {
        carrierAccess.requireCarrier(maCode);
        return ResponseEntity.ok(ApiResponse.success(shipmentService.updateStatus(maCode, id, request)));
    }

    @PatchMapping("/requests/{id}/result")
    public ResponseEntity<ApiResponse<ShipmentDetailResponse>> updateResult(
            @PathVariable String maCode,
            @PathVariable Integer id,
            @Valid @RequestBody UpdateShipmentRequest request) {
        carrierAccess.requireCarrier(maCode);
        return ResponseEntity.ok(ApiResponse.success(shipmentService.updateResult(maCode, id, request)));
    }
}
