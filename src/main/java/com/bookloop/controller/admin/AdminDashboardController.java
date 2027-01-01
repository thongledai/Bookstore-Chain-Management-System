package com.bookloop.controller.admin;

import com.bookloop.dto.admin.AdminDashboardSummaryResponse;
import com.bookloop.dto.common.ApiResponse;
import com.bookloop.service.admin.AdminDashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Cả /api/admin/** đã chặn theo QUAN_TRI_VIEN trong SecurityConfig
@RestController
@RequestMapping("/api/admin/dashboard")
@RequiredArgsConstructor
public class AdminDashboardController {

    private final AdminDashboardService adminDashboardService;

    @GetMapping("/summary")
    public ApiResponse<AdminDashboardSummaryResponse> summary() {

        return ApiResponse.success(
                adminDashboardService.getSummary()
        );
    }
}
