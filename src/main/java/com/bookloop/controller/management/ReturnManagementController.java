package com.bookloop.controller.management;

import com.bookloop.dto.common.ApiResponse;
import com.bookloop.dto.order.ReturnRequestDto.ChoQuanLy;
import com.bookloop.dto.order.ReturnRequestDto.NoiDung;
import com.bookloop.service.order.ReturnService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Quản lý phân xử khiếu nại trả hàng. Quyền do luật /api/management/** kiểm. */
@RestController
@RequestMapping("/api/management/returns")
@RequiredArgsConstructor
public class ReturnManagementController {

    private final ReturnService returnService;

    @GetMapping
    public ApiResponse<List<ChoQuanLy>> list() {
        return ApiResponse.success(returnService.forManager());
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
