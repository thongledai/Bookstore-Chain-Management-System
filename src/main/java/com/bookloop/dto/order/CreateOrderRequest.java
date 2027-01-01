package com.bookloop.dto.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateOrderRequest {

    @NotNull(message = "Mã địa chỉ giao hàng không được để trống")
    private Integer maDiaChi;

    @NotBlank(message = "Phương thức thanh toán không được để trống")
    private String phuongThucTT;

    // Những dòng trong giỏ mà khách đã tích
    @NotEmpty(message = "Bạn chưa chọn cuốn nào để đặt hàng")
    private List<Integer> maCTGioHangs;

    // Mỗi cửa hàng chọn hãng và ghi chú riêng
    @NotEmpty(message = "Bạn chưa chọn đơn vị vận chuyển cho từng cửa hàng")
    @Valid
    private List<StoreOrderOptionRequest> storeOrders;

    @Size(max = 50, message = "Mã voucher tối đa 50 ký tự")
    private String codeVoucherSan;

    @Size(max = 50, message = "Mã voucher tối đa 50 ký tự")
    private String codeVoucherShip;
}