package com.bookloop.dto.order;

import com.bookloop.dto.catalog.ReviewResponse;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderItemResponse {
    private Integer maCTDH;
    private Integer maSach;
    private String tenSach;
    private String hinhAnhUrl;
    private Integer soLuong;
    private BigDecimal donGia;
    private BigDecimal thanhTien;
    private BigDecimal giaGoc;
    private boolean coTheDanhGia;
    private ReviewResponse danhGia;
}
