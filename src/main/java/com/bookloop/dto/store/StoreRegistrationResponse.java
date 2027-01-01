package com.bookloop.dto.store;

/** Kết quả đăng ký mở cửa hàng. maTK là tài khoản Chủ cửa hàng vừa tạo, trình duyệt dùng để chuyển qua luôn. */
public record StoreRegistrationResponse(
        Integer maTK,
        StoreResponse cuaHang
) {
}
