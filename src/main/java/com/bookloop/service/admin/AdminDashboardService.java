package com.bookloop.service.admin;

import com.bookloop.constant.auth.AccountStatus;
import com.bookloop.constant.auth.Role;
import com.bookloop.dto.admin.AdminDashboardSummaryResponse;
import com.bookloop.dto.admin.AdminDashboardSummaryResponse.PhanBoVaiTro;
import com.bookloop.repository.admin.AdminDashboardRepository;
import com.bookloop.repository.admin.AdminDashboardRepository.CodeCount;
import com.bookloop.repository.identity.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

// Ở đây chỉ có người dùng, tài khoản, vai trò. Doanh thu xem AdminReportService.
@Service
@RequiredArgsConstructor
public class AdminDashboardService {

    private final UserRepository userRepository;
    private final AdminDashboardRepository adminDashboardRepository;

    @Transactional(readOnly = true)
    public AdminDashboardSummaryResponse getSummary() {

        Map<String, Long> theoTrangThai =
                toMap(adminDashboardRepository.countAccountsGroupedByStatus());

        Map<String, Long> theoVaiTro =
                toMap(adminDashboardRepository.countAccountsGroupedByRole());

        // Chạy theo enum để thứ tự không đổi, vai trò chưa có ai thì bỏ qua
        List<PhanBoVaiTro> phanBoVaiTro = Arrays.stream(Role.values())
                .filter(vaiTro -> theoVaiTro.getOrDefault(vaiTro.name(), 0L) > 0)
                .map(vaiTro -> new PhanBoVaiTro(
                        vaiTro.name(),
                        vaiTro.getDisplayName(),
                        theoVaiTro.get(vaiTro.name())
                ))
                .toList();

        return AdminDashboardSummaryResponse.builder()
                .tongNguoiDung(userRepository.count())
                .tongTaiKhoan(theoTrangThai.values().stream().mapToLong(Long::longValue).sum())
                .taiKhoanHoatDong(count(theoTrangThai, AccountStatus.HOAT_DONG))
                .accountLocked(count(theoTrangThai, AccountStatus.BI_KHOA))
                .taiKhoanChoXacThuc(count(theoTrangThai, AccountStatus.CHO_XAC_THUC))
                .phanBoVaiTro(phanBoVaiTro)
                .build();
    }

    private Map<String, Long> toMap(List<CodeCount> rows) {
        return rows.stream()
                .collect(Collectors.toMap(CodeCount::getCode, CodeCount::getTotal));
    }

    private long count(Map<String, Long> theoTrangThai, AccountStatus trangThai) {
        return theoTrangThai.getOrDefault(trangThai.name(), 0L);
    }
}
