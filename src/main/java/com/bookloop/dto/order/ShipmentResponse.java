package com.bookloop.dto.order;

import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

/** Cửa hàng xác nhận đơn rồi mới có phần này */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShipmentResponse {
    private String maVanDon;
    private String trangThaiVanChuyen;
    private String tenTrangThai;
    private Integer soLanGiaoThatBai;
    private String ghiChuGiaoHang;
    private LocalDateTime ngayCapNhat;

    // Cũ trước, mới sau
    private List<ShipmentEventResponse> lichSu;
}
