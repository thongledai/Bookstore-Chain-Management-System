package com.bookloop.controller.admin;

import com.bookloop.dto.admin.AdminRevenueReportResponse;
import com.bookloop.dto.common.ApiResponse;
import com.bookloop.dto.management.StatsDto.DanhMucThongKe;
import com.bookloop.dto.management.StatsDto.DongTienSan;
import com.bookloop.service.admin.AdminReportService;
import com.bookloop.service.management.OperationsStatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

// Cả /api/admin/** đã chặn theo QUAN_TRI_VIEN trong SecurityConfig
@RestController
@RequestMapping("/api/admin/reports")
@RequiredArgsConstructor
public class AdminReportController {

    private final AdminReportService adminReportService;
    private final OperationsStatsService operationsStatsService;

    // Chỉ xem và xuất CSV, số liệu lấy chung với trang Thống kê của Quản lý
    @GetMapping("/dong-tien")
    public ApiResponse<DongTienSan> dongTien(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay) {
        return ApiResponse.success(operationsStatsService.dongTien(tuNgay, denNgay));
    }

    @GetMapping("/theo-danh-muc")
    public ApiResponse<List<DanhMucThongKe>> theoDanhMuc(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tuNgay,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate denNgay) {
        return ApiResponse.success(operationsStatsService.danhMuc(tuNgay, denNgay));
    }

    // yyyy-MM-dd, tính cả ngày đầu lẫn ngày cuối
    @GetMapping("/revenue")
    public ApiResponse<AdminRevenueReportResponse> revenue(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate tuNgay,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate denNgay
    ) {

        return ApiResponse.success(
                adminReportService.getRevenue(tuNgay, denNgay)
        );
    }
}
