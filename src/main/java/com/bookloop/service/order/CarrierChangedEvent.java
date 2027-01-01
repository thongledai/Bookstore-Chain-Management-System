package com.bookloop.service.order;

/**
 * Cửa hàng xác nhận hoặc hủy đơn của hãng nào thì phát ra, trang của hãng đó tự tải lại.
 *
 * @param maCode mã hãng viết hoa, giống trên URL /shipping/{maCode}
 */
public record CarrierChangedEvent(String maCode) {
}
