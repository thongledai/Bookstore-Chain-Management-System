package com.bookloop.dto.payment;

/** Để trang thanh toán biết có hiện chuyển khoản không */
public record PaymentConfigResponse(
        boolean chuyenKhoan,
        int soPhut
) {
}
