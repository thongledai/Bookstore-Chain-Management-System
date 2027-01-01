package com.bookloop.dto.payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransferRequestResponse(
        Integer maYeuCau,
        String loai,
        String trangThai,
        BigDecimal soTien,
        // Nội dung chuyển khoản, ví dụ HT15
        String noiDungChuyenKhoan,
        Integer maDH,
        Integer maDHCH,
        String lyDo,
        String tenNguoiNhan,
        String emailNguoiNhan,
        String soDienThoaiNguoiNhan,
        String tenCuaHang,
        String maNganHang,
        String soTaiKhoan,
        String tenChuTaiKhoan,
        // Ảnh QR để chuyển tiền, trống khi chưa đủ thông tin
        String qrUrl,
        LocalDateTime ngayTao,
        LocalDateTime ngayXuLy,
        // Ai hủy (KHACH_HANG, CUA_HANG, HE_THONG) và vì sao, trống nếu không phải do hủy đơn
        String huyBoi,
        String lyDoHuy,
        String maDotChi
) {
}
