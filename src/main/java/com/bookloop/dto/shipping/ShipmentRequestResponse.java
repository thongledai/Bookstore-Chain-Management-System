package com.bookloop.dto.shipping;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class ShipmentRequestResponse {
    private Integer maDHCH;
    private Integer maDH;
    // Hãng khách đã chọn
    private Integer maDVVC;
    private String maCode;
    private String tenDonVi;
    private String maVanDon;
    private String trangThaiDonHang;
    private String trangThaiThanhToan;
    private BigDecimal tongTien;
    private BigDecimal phiShip;
    private LocalDateTime ngayCapNhat;
    private String ghiChu;
}
