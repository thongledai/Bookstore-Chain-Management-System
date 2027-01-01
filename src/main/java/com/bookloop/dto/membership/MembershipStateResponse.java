package com.bookloop.dto.membership;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record MembershipStateResponse(
        boolean dangHoatDong,
        LocalDateTime batDau,
        LocalDateTime ketThuc,
        Benefit quyenLoi,
        Birthday sinhNhat,
        long soCuon,
        List<Milestone> moc,
        List<HoldResponse> giuSach
) {

    public record Benefit(LocalDateTime batDau, LocalDateTime ketThuc, Voucher freeship, Voucher voucher) {
    }

    public record Voucher(String code, int tong, int conLai) {
    }

    public record Birthday(LocalDate ngaySinh, boolean doiDuoc, boolean dungThang, String quaDaChon,
                           String trangThai, String maVanDon) {
    }

    public record Milestone(Integer soCuon, Integer maQua, String trangThai, String maVanDon, String diaChi,
                            String tenQua, String moTa, String hinhAnhUrl) {
    }
}
