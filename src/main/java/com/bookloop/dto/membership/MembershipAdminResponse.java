package com.bookloop.dto.membership;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record MembershipAdminResponse(
        int soHoiVien,
        BigDecimal doanhThuThang,
        long quaCanGui,
        List<Plan> goi,
        List<Milestone> moc,
        List<Gift> quaTang
) {

    public record Plan(Integer maGoi, String ten, Integer soThang, BigDecimal gia, boolean dangBan) {
    }

    public record Milestone(Integer maMoc, Integer soCuon, String tenQua, String moTa, String hinhAnhUrl,
                            Integer soLuongTon, boolean dangDung, long soKhachCho) {
    }

    public record Gift(Integer maQua, String nguon, Integer maMoc, Integer soCuon, String tenQua, String trangThai,
                       String hoTen, String email, String tenNguoiNhan, String soDienThoai, String diaChi,
                       String maVanDon, LocalDateTime ngayTao, LocalDateTime ngayGui, LocalDateTime ngayGiao) {
    }
}
