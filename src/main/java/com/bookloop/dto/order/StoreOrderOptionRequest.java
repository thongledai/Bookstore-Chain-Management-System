package com.bookloop.dto.order;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

/** Khách chọn hãng nào và dặn gì cho từng cửa hàng */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StoreOrderOptionRequest {

    @NotNull(message = "Mã cửa hàng không được để trống")
    private Integer maCH;

    @NotNull(message = "Bạn chưa chọn đơn vị vận chuyển cho từng cửa hàng")
    private Integer maDVVC;

    @Size(max = 1000, message = "Ghi chú không được vượt quá 1000 ký tự")
    private String ghiChu;

    @Size(max = 50, message = "Mã voucher tối đa 50 ký tự")
    private String codeVoucherShop;
}
