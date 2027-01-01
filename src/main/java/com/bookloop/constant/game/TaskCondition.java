package com.bookloop.constant.game;

public enum TaskCondition {
    SO_TRANG_DUOI("Sách dưới ... trang", ValueKind.SO),
    SO_TRANG_TREN("Sách trên ... trang", ValueKind.SO),
    NAM_TRUOC("Sách in trước năm ...", ValueKind.SO),
    NAM_TU("Sách in từ năm ... trở đi", ValueKind.SO),
    GIA_DUOI("Sách giá dưới ... đồng", ValueKind.SO),
    GIA_TREN("Sách giá trên ... đồng", ValueKind.SO),
    DANH_MUC("Sách thuộc danh mục", ValueKind.DANH_MUC),
    TRINH_DO("Sách có độ khó", ValueKind.TRINH_DO),
    MUC_DICH("Sách có mục đích đọc", ValueKind.MUC_DICH),
    SHOP_MOI("Shop chưa mua trong mùa này", ValueKind.KHONG),
    TAC_GIA_MOI("Tác giả chưa mua trong mùa này", ValueKind.KHONG),
    DANH_MUC_MOI("Danh mục chưa mua trong mùa này", ValueKind.KHONG),
    SO_TUA_TRONG_DON("Đơn một shop có từ ... tựa sách", ValueKind.SO);

    public enum ValueKind { SO, DANH_MUC, TRINH_DO, MUC_DICH, KHONG }

    private final String nhan;
    private final ValueKind kieuGiaTri;

    TaskCondition(String nhan, ValueKind kieuGiaTri) {
        this.nhan = nhan;
        this.kieuGiaTri = kieuGiaTri;
    }

    public String getNhan() {
        return nhan;
    }

    public ValueKind getKieuGiaTri() {
        return kieuGiaTri;
    }
}
