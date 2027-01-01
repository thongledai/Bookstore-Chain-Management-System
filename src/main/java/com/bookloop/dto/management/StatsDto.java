package com.bookloop.dto.management;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Số liệu vận hành. Quản lý xem để xử lý việc, Admin xem tổng và xuất CSV. */
public final class StatsDto {

    private StatsDto() {
    }

    /** @param sanDangGiu khách trả vào - đã hoàn - đã chi cửa hàng - hoa hồng - phí ship đơn đã giao */
    public record DongTienSan(
            BigDecimal khachDaTra,
            BigDecimal daHoan,
            BigDecimal daChiCuaHang,
            BigDecimal hoaHong,
            BigDecimal phiShipDonDaGiao,
            BigDecimal sanDangGiu,
            long bankTransactionMismatch
    ) {
    }

    public record CuaHangThongKe(
            Integer maCH,
            String tenCuaHang,
            BigDecimal revenue,
            long soDonHoanTat,
            long tongDon,
            long soDonHuyBoiShop,
            // % đơn do chính cửa hàng hủy
            BigDecimal tyLeHuyBoiShop,
            // Trung bình mấy giờ thì cửa hàng xác nhận đơn, null nếu chưa xác nhận đơn nào
            BigDecimal gioXacNhanTrungBinh,
            // Số sao trung bình, null nếu chưa ai đánh giá
            BigDecimal diemDanhGia,
            long soDanhGia
    ) {
    }

    public record DonQuaHan(
            Integer maDHCH,
            Integer maDH,
            Integer maCH,
            String tenCuaHang,
            LocalDateTime ngayDat,
            long gioChoXacNhan
    ) {
    }

    public record VanChuyenThongKe(
            String tenDonVi,
            long soDon,
            long giaoThanhCong,
            long hoanTra,
            BigDecimal tyLeThanhCong,
            BigDecimal tyLeHoan,
            BigDecimal gioGiaoTrungBinh
    ) {
    }

    public record HuyTheoBen(String ben, long soDon) {
    }

    public record HoanTheoTuan(LocalDate tuNgay, BigDecimal soTien, long soKhoan) {
    }

    public record HuyHoan(
            List<HuyTheoBen> huyTheoBen,
            List<HoanTheoTuan> hoanTheoTuan,
            BigDecimal gioXuLyHoanTrungBinh
    ) {
    }

    public record DanhMucThongKe(
            Integer maDM,
            String tenDanhMuc,
            BigDecimal revenue,
            BigDecimal hoaHong,
            BigDecimal tyLeDangApDung
    ) {
    }

    public record KiemDuyetThongKe(long cuaHangCho, long sachCho, BigDecimal tyLeTuChoi) {
    }

    public record ThongKe(
            LocalDate tuNgay,
            LocalDate denNgay,
            DongTienSan dongTien,
            List<CuaHangThongKe> cuaHang,
            List<DonQuaHan> donQuaHan,
            List<VanChuyenThongKe> vanChuyen,
            HuyHoan huyHoan,
            List<DanhMucThongKe> danhMuc,
            KiemDuyetThongKe kiemDuyet
    ) {
    }
}
