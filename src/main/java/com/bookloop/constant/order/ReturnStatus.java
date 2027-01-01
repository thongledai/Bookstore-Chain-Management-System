package com.bookloop.constant.order;

/**
 * Trạng thái yêu cầu trả hàng (sau khi khách đã nhận).
 *
 *   CHO_CUA_HANG --cửa hàng đồng ý--> CHAP_NHAN --đã nhận lại sách--> HOAN_TAT (hoàn tiền)
 *        |                               ^
 *        +--cửa hàng từ chối--> CUA_HANG_TU_CHOI --khách khiếu nại--> KHIEU_NAI --quản lý--> CHAP_NHAN | TU_CHOI
 */
public enum ReturnStatus {
    CHO_CUA_HANG("Chờ cửa hàng phản hồi"),
    CUA_HANG_TU_CHOI("Cửa hàng từ chối"),
    KHIEU_NAI("Đang khiếu nại"),
    CHAP_NHAN("Được trả hàng, chờ cửa hàng nhận lại sách"),
    HOAN_TAT("Đã trả hàng"),
    TU_CHOI("Khiếu nại bị từ chối");

    private final String tenHienThi;

    ReturnStatus(String tenHienThi) {
        this.tenHienThi = tenHienThi;
    }

    public String getDisplayName() {
        return tenHienThi;
    }
}
