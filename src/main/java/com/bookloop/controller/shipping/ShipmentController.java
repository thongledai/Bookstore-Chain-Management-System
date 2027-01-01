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
 * API cho hãng vận chuyển, phải đăng nhập đúng tài khoản của hãng trên URL:
 *   /api/shipping/GHN/...   /api/shipping/JT/...
 * Thêm hãng mới là có API ngay, khỏi sửa code.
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

    // Nhận đơn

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

    // Cập nhật trạng thái và kết quả giao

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
