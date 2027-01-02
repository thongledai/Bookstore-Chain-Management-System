package com.bookloop.repository.catalog;

import com.bookloop.constant.catalog.ApprovalStatus;
import com.bookloop.constant.catalog.PostStyle;
import com.bookloop.constant.catalog.PostType;
import com.bookloop.constant.catalog.SaleStatus;
import com.bookloop.entity.catalog.BookPost;
import com.bookloop.repository.LikePattern;
import org.springframework.data.jpa.domain.Specification;

public final class BookPostSpecifications {
    private BookPostSpecifications() {
    }

    /** Bài đã duyệt và sách của bài vẫn đang bán */
    public static Specification<BookPost> publicVisible() {
        String duyet = ApprovalStatus.DA_DUYET.name();
        String ban = SaleStatus.DANG_BAN.name();
        return (root, query, cb) -> cb.and(
                cb.equal(root.get("trangThaiDuyet"), duyet),
                cb.equal(root.get("sach").get("trangThaiDuyet"), duyet),
                cb.equal(root.get("sach").get("trangThaiBan"), ban),
                cb.equal(root.get("sach").get("cuaHang").get("trangThaiDuyet"), duyet),
                cb.equal(root.get("sach").get("tuaSach").get("trangThaiBan"), ban),
                cb.equal(root.get("sach").get("tuaSach").get("danhMuc").get("trangThaiBan"), ban));
    }

    public static Specification<BookPost> hasId(Integer maBaiDang) {
        return (root, query, cb) -> cb.equal(root.get("maBaiDang"), maBaiDang);
    }

    public static Specification<BookPost> ofType(PostType loai) {
        return (root, query, cb) -> cb.equal(root.get("loai"), loai);
    }

    public static Specification<BookPost> ofBook(Integer maSach) {
        return (root, query, cb) -> cb.equal(root.get("sach").get("maSach"), maSach);
    }

    public static Specification<BookPost> ofStore(Integer maCH) {
        return (root, query, cb) -> cb.equal(root.get("sach").get("cuaHang").get("maCH"), maCH);
    }

    public static Specification<BookPost> withStatus(ApprovalStatus status) {
        return (root, query, cb) -> cb.equal(root.get("trangThaiDuyet"), status.name());
    }

    public static Specification<BookPost> ofStyle(PostStyle kieu) {
        return (root, query, cb) -> cb.equal(root.get("kieu"), kieu);
    }

    public static Specification<BookPost> matching(String tuKhoa) {
        String pattern = LikePattern.contains(tuKhoa);
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("tieuDe")), pattern, LikePattern.ESCAPE),
                cb.like(cb.lower(root.get("sach").get("tuaSach").get("tenSach")), pattern, LikePattern.ESCAPE),
                cb.like(cb.lower(root.get("sach").get("cuaHang").get("tenCuaHang")), pattern, LikePattern.ESCAPE));
    }
}
