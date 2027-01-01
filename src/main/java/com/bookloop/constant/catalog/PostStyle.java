package com.bookloop.constant.catalog;

/** Mỗi kiểu chỉ thuộc video hoặc lật thử */
public enum PostStyle {
    GIOI_THIEU(PostType.VIDEO),
    QUANG_CAO(PostType.VIDEO),
    TRICH_DOAN(PostType.LAT_THU),
    COT_TRUYEN(PostType.LAT_THU),
    TOM_TAT(PostType.LAT_THU);

    private final PostType loai;

    PostStyle(PostType loai) {
        this.loai = loai;
    }

    public PostType getLoai() {
        return loai;
    }
}
