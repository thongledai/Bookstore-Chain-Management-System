package com.bookloop.repository.catalog;

import com.bookloop.constant.catalog.SaleStatus;
import com.bookloop.constant.catalog.ApprovalStatus;
import com.bookloop.dto.catalog.BookSearchRequest;
import com.bookloop.entity.catalog.Book;
import com.bookloop.entity.system.Review;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.Locale;

public final class BookSpecifications {
    private BookSpecifications() {
    }

    public static Specification<Book> publicVisible() {
        return (root, query, cb) -> cb.and(
                cb.equal(root.get("trangThaiDuyet"), ApprovalStatus.DA_DUYET.name()),
                cb.equal(root.get("trangThaiBan"), SaleStatus.DANG_BAN.name()),
                cb.equal(root.join("cuaHang").get("trangThaiDuyet"), ApprovalStatus.DA_DUYET.name()),
                cb.equal(root.get("tuaSach").get("trangThaiBan"), SaleStatus.DANG_BAN.name()),
                cb.equal(root.get("tuaSach").get("danhMuc").get("trangThaiBan"), SaleStatus.DANG_BAN.name())
        );
    }

    public static Specification<Book> search(BookSearchRequest request) {
        Specification<Book> specification = publicVisible();
        if (request.getTuKhoa() != null && !request.getTuKhoa().isBlank()) {
            String pattern = "%" + escapeLike(request.getTuKhoa().trim().toLowerCase(Locale.ROOT)) + "%";
            specification = specification.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("tuaSach").get("tenSach")), pattern, '\\'),
                    cb.like(cb.lower(root.get("tuaSach").get("tacGia")), pattern, '\\'),
                    cb.like(cb.lower(root.get("tuaSach").get("nhaXuatBan")), pattern, '\\')
            ));
        }
        if (request.getMaDM() != null) {
            specification = specification.and((root, query, cb) ->
                    cb.equal(root.get("tuaSach").get("danhMuc").get("maDM"), request.getMaDM()));
        }
        if (request.getMaCH() != null) {
            specification = specification.and((root, query, cb) ->
                    cb.equal(root.get("cuaHang").get("maCH"), request.getMaCH()));
        }
        if (request.getGiaTu() != null) {
            specification = specification.and((root, query, cb) ->
                    cb.greaterThanOrEqualTo(root.get("giaBan"), request.getGiaTu()));
        }
        if (request.getGiaDen() != null) {
            specification = specification.and((root, query, cb) ->
                    cb.lessThanOrEqualTo(root.get("giaBan"), request.getGiaDen()));
        }
        if (request.getSoSaoTu() != null) {
            specification = specification.and((root, query, cb) -> {
                Subquery<Double> averageRating = query.subquery(Double.class);
                Root<Review> review = averageRating.from(Review.class);
                averageRating.select(cb.avg(review.<Integer>get("soSao").cast(Double.class)));
                averageRating.where(
                        cb.equal(review.get("chiTietDonHang").get("sach").get("maSach"), root.get("maSach")),
                        cb.between(review.get("soSao"), 1, 5));
                return cb.greaterThanOrEqualTo(averageRating, request.getSoSaoTu().doubleValue());
            });
        }
        if (request.getKhoangGia() != null && !request.getKhoangGia().isBlank()) {
            specification = specification.and((root, query, cb) -> switch (request.getKhoangGia()) {
                case "DUOI_50000" -> cb.lessThan(root.get("giaBan"), new BigDecimal("50000"));
                case "TU_50000_DEN_150000" -> cb.between(root.get("giaBan"),
                        new BigDecimal("50000"), new BigDecimal("150000"));
                case "TREN_150000" -> cb.greaterThan(root.get("giaBan"), new BigDecimal("150000"));
                default -> throw new IllegalArgumentException("Khoảng giá không hợp lệ");
            });
        }
        if (request.getConHang() != null) {
            specification = specification.and((root, query, cb) -> Boolean.TRUE.equals(request.getConHang())
                    ? cb.greaterThan(cb.coalesce(root.<Integer>get("soLuongTon"), 0), 0)
                    : cb.lessThanOrEqualTo(cb.coalesce(root.<Integer>get("soLuongTon"), 0), 0));
        }
        return specification;
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%")
                .replace("_", "\\_").replace("[", "\\[");
    }
}
