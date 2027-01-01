package com.bookloop.dto.order;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StoreOrderResponse {
    private Integer maDHCH;
    private Integer maCH;
    private String tenCuaHang;
    private BigDecimal tienHangCH;
    private BigDecimal phiShipCH;
    private BigDecimal giamGiaSanPhanBo;
    private BigDecimal giamGiaShop;
    private String codeVoucherShop;
    private BigDecimal tongTienShopOrder;
    private String trangThaiDonHang;
    private String tenTrangThaiDonHang;
    private String trangThaiThanhToanShop;

    // Khách dặn riêng cửa hàng này
    private String ghiChu;

    // Hãng khách đã chọn
    private Integer maDVVC;
    private String tenDonViVanChuyen;

    // Lúc khách đặt, hiện ở dòng "Chờ xử lý"
    private LocalDateTime ngayTao;
    private LocalDateTime ngayXacNhan;

    // Giao xong hoặc hoàn trả rồi mới có
    private LocalDateTime ngayGiao;
    private LocalDateTime ngayHoanTra;

    private LocalDateTime ngayHuy;
    private String huyBoi;
    private String lyDoHuy;

    private CancelRequestResponse yeuCauHuy;

    // Hạn cuối để trả hàng và yêu cầu đã gửi (nếu có)
    private LocalDateTime hanTraHang;
    private boolean coTheTraHang;
    private ReturnRequestDto.TomTat yeuCauTra;

    // Giao xong mới có
    private BigDecimal commissionTien;
    private BigDecimal doanhThuShop;

    // null khi cửa hàng chưa xác nhận
    private ShipmentResponse vanChuyen;

    private List<OrderItemResponse> items;

    private MysteryBagResponse tuiMu;
}
