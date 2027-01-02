package com.bookloop.repository.order;

import com.bookloop.entity.order.ReturnRequest;
import com.bookloop.repository.LikePattern;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class ReturnRequestSpecifications {
    private ReturnRequestSpecifications() {
    }

    public static Specification<ReturnRequest> withStatusIn(Collection<String> trangThais) {
        return (root, query, cb) -> root.get("trangThai").in(trangThais);
    }

    public static Specification<ReturnRequest> matching(String tuKhoa) {
        String pattern = LikePattern.contains(tuKhoa);
        Integer maDon = orderNumber(tuKhoa);
        return (root, query, cb) -> {
            List<Predicate> dieuKien = new ArrayList<>();
            dieuKien.add(cb.like(cb.lower(root.get("donHangCuaHang").get("cuaHang").get("tenCuaHang")), pattern, LikePattern.ESCAPE));
            dieuKien.add(cb.like(cb.lower(root.get("nguoiDung").get("hoTen")), pattern, LikePattern.ESCAPE));
            dieuKien.add(cb.like(cb.lower(root.get("nguoiDung").get("soDienThoai")), pattern, LikePattern.ESCAPE));
            if (maDon != null) {
                dieuKien.add(cb.equal(root.get("donHangCuaHang").get("maDHCH"), maDon));
            }
            return cb.or(dieuKien.toArray(new Predicate[0]));
        };
    }

    private static Integer orderNumber(String tuKhoa) {
        String so = tuKhoa.trim().replaceFirst("^#", "");
        return so.matches("\\d{1,9}") ? Integer.valueOf(so) : null;
    }
}
