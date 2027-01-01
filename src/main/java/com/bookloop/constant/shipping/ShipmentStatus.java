package com.bookloop.constant.shipping;

import com.bookloop.constant.order.OrderStatus;

/** Trạng thái giao hàng do hãng báo về. Cửa hàng xác nhận đơn rồi mới có. */
public enum ShipmentStatus {

    /** Hãng đã nhận đơn nhưng chưa cử ai đi lấy */
    CHO_LAY_HANG("Chờ lấy hàng", OrderStatus.DA_XAC_NHAN),
    DANG_LAY_HANG("Đang lấy hàng", OrderStatus.DANG_LAY_HANG),
    DA_LAY_HANG("Đã lấy hàng", OrderStatus.DA_LAY_HANG),
    DANG_GIAO("Đang giao", OrderStatus.DANG_GIAO),
    DA_GIAO("Đã giao", OrderStatus.DA_GIAO),
    /**
     * Giao hỏng một lần, khách vẫn thấy "Đang giao". Hãng chuyển về DANG_GIAO để giao lại,
     * hỏng đủ shipping.max-delivery-attempts lần thì tự thành DA_HOAN_TRA (xem ShipmentSyncService).
     */
    GIAO_THAT_BAI("Giao thất bại", OrderStatus.DANG_GIAO),
    /** Hết lượt giao thì code tự chuyển sang đây, hãng không chọn được */
    DA_HOAN_TRA("Đã hoàn trả", OrderStatus.DA_HOAN_TRA),
    DA_HUY("Đã hủy", OrderStatus.DA_HUY);

    private final String tenHienThi;
    private final OrderStatus orderStatus;

    ShipmentStatus(String tenHienThi, OrderStatus orderStatus) {
        this.tenHienThi = tenHienThi;
        this.orderStatus = orderStatus;
    }

    public String getDisplayName() {
        return tenHienThi;
    }

    /** Đơn của cửa hàng lúc này hiện trạng thái gì */
    public OrderStatus toOrderStatus() {
        return orderStatus;
    }

    public boolean isFinal() {
        return this == DA_GIAO || this == DA_HOAN_TRA || this == DA_HUY;
    }

    /**
     * Bước chuyển đơn vị vận chuyển được phép báo (cổng đối tác và đồng bộ API).
     * Không có bước nào tới DA_HOAN_TRA: hoàn hàng chỉ do hệ thống tự chuyển sau lần giao thất bại cuối cùng.
     */
    public boolean canMoveTo(ShipmentStatus next) {
        return switch (this) {
            case CHO_LAY_HANG -> next == DANG_LAY_HANG || next == DA_LAY_HANG || next == DANG_GIAO;
            case DANG_LAY_HANG -> next == DA_LAY_HANG || next == DANG_GIAO;
            case DA_LAY_HANG -> next == DANG_GIAO;
            case DANG_GIAO -> next == DA_GIAO || next == GIAO_THAT_BAI;
            // Giao hỏng mà còn lượt thì chỉ có giao lại
            case GIAO_THAT_BAI -> next == DANG_GIAO;
            case DA_GIAO, DA_HOAN_TRA, DA_HUY -> false;
        };
    }

    public static ShipmentStatus fromName(String value) {
        if (value == null) {
            return null;
        }
        try {
            return valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}