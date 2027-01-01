package com.bookloop.dto.admin;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
@AllArgsConstructor
public class AdminDashboardSummaryResponse {

    // Đếm theo người (nguoi_dung). Một người có thể có nhiều tài khoản.
    private long tongNguoiDung;

    // Mấy số dưới đếm theo tài khoản (tai_khoan)
    private long tongTaiKhoan;

    private long taiKhoanHoatDong;

    private long accountLocked;

    private long taiKhoanChoXacThuc;

    private List<PhanBoVaiTro> phanBoVaiTro;

    public record PhanBoVaiTro(
            String vaiTro,
            String tenHienThi,
            long soLuong
    ) {
    }
}
