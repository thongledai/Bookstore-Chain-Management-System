package com.bookloop.controller.management;

import com.bookloop.constant.order.ReturnStatus;
import com.bookloop.dto.catalog.PageResponse;
import com.bookloop.dto.common.ApiResponse;
import com.bookloop.dto.order.ReturnRequestDto.ChoQuanLy;
import com.bookloop.dto.order.ReturnRequestDto.NoiDung;
import com.bookloop.service.order.ReturnService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;


/** Quản lý xử khiếu nại trả hàng */
@RestController
@RequestMapping("/api/management/returns")
@RequiredArgsConstructor
public class ReturnManagementController {

    private final ReturnService returnService;

    @GetMapping
    public ApiResponse<PageResponse<ChoQuanLy>> list(
            @RequestParam(required = false) ReturnStatus trangThai,
            @RequestParam(defaultValue = "false") boolean tatCa,
            @RequestParam(required = false) String tuKhoa,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(returnService.forManager(trangThai, tatCa, tuKhoa, page, size));
    }

    @PostMapping("/{maDHCH}/accept")
    public ApiResponse<Void> accept(@PathVariable Integer maDHCH, @Valid @RequestBody NoiDung request) {
        returnService.managerAccept(maDHCH, request.noiDung());
        return ApiResponse.success("Đã chấp nhận trả hàng");
    }

    @PostMapping("/{maDHCH}/reject")
    public ApiResponse<Void> reject(@PathVariable Integer maDHCH, @Valid @RequestBody NoiDung request) {
        returnService.managerReject(maDHCH, request.noiDung());
        return ApiResponse.success("Đã từ chối khiếu nại");
    }

    @PostMapping("/{maDHCH}/complete")
    public ApiResponse<Void> complete(@PathVariable Integer maDHCH) {
        returnService.managerComplete(maDHCH);
        return ApiResponse.success("Đã hoàn tất trả hàng");
    }
}
