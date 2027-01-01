package com.bookloop.service.order;

import java.util.Set;

/**
 * Đơn vừa tạo hoặc đổi trạng thái thì phát ra, trang đơn hàng của khách và cửa hàng tự tải lại.
 *
 * @param maDH     mã đơn tổng
 * @param maDHCH   đơn của cửa hàng vừa đổi
 * @param maTKNhan báo cho tài khoản nào: khách mua và chủ cửa hàng
 */
public record OrderChangedEvent(Integer maDH, Integer maDHCH, Set<Integer> maTKNhan) {
}
