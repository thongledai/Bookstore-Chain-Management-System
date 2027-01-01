package com.bookloop.dto.payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentSessionResponse(
        Integer maPhien,
        String maThanhToan,
        BigDecimal soTien,
        String trangThai,
        LocalDateTime hetHanLuc,
        // Tính ở server vì đồng hồ máy khách có thể sai
        long conLaiGiay,
        String qrUrl,
        String maNganHang,
        String soTaiKhoan,
        String tenTaiKhoan,
        // Tiền về và có đơn rồi mới có giá trị
        Integer maDH,
        boolean hoiVien,
        boolean tuiMu
) {
}
