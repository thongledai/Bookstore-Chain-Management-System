package com.bookloop.service.mystery;

import com.bookloop.constant.catalog.ApprovalStatus;
import com.bookloop.constant.catalog.SaleStatus;
import com.bookloop.constant.order.OrderStatus;
import com.bookloop.entity.mystery.MysteryConfig;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class MysteryReader {

    private final EntityManager entityManager;

    public record Row(MysteryPicker.Candidate sach, Integer maDM) {
    }

    public List<Row> available(Integer maND, MysteryConfig config) {
        Set<Integer> daMua = maND == null ? Set.of() : purchasedTitles(maND);
        return entityManager.createQuery("""
                        select s.maSach, t.maTuaSach, c.maCH, s.giaBan, d.maDM, u.maND
                        from MysteryBook m join Book s on s.maSach = m.maSach
                        join s.tuaSach t join t.danhMuc d join s.cuaHang c join c.chuShop u
                        join MysteryShop p on p.maCH = c.maCH
                        where m.soLuong > 0 and s.soLuongTon > 0 and s.giaBan <= :toiDa
                          and p.dangThamGia = true and p.giaTui = :giaTui
                          and p.giaTriToiThieu = :toiThieu and p.giaTriToiDa = :toiDa
                          and s.trangThaiDuyet = :duyet and s.trangThaiBan = :ban and c.trangThaiDuyet = :duyet
                          and t.trangThaiBan = :ban and d.trangThaiBan = :ban
                        """, Object[].class)
                .setParameter("giaTui", config.getGiaTui())
                .setParameter("toiThieu", config.getGiaTriToiThieu())
                .setParameter("toiDa", config.getGiaTriToiDa())
                .setParameter("duyet", ApprovalStatus.DA_DUYET.name())
                .setParameter("ban", SaleStatus.DANG_BAN.name())
                .getResultList().stream()
                .filter(r -> !Objects.equals(r[5], maND) && !daMua.contains((Integer) r[1]))
                .filter(r -> isWholeDong((BigDecimal) r[3]))
                .map(r -> new Row(new MysteryPicker.Candidate(
                        (Integer) r[0], (Integer) r[1], (Integer) r[2], ((BigDecimal) r[3]).longValue()), (Integer) r[4]))
                .toList();
    }

    private Set<Integer> purchasedTitles(Integer maND) {
        return new HashSet<>(entityManager.createQuery("""
                        select distinct t.maTuaSach from OrderItem i join i.sach s join s.tuaSach t
                        join i.donHangCuaHang o join o.donHang d
                        where d.nguoiMua.maND = :maND and o.trangThaiDonHang <> :daHuy
                        """, Integer.class)
                .setParameter("maND", maND)
                .setParameter("daHuy", OrderStatus.DA_HUY.name())
                .getResultList());
    }

    private static boolean isWholeDong(BigDecimal gia) {
        return gia.stripTrailingZeros().scale() <= 0;
    }
}
