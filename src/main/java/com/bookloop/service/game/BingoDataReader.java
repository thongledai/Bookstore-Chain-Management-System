package com.bookloop.service.game;

import com.bookloop.constant.catalog.ApprovalStatus;
import com.bookloop.constant.catalog.ReadingLevel;
import com.bookloop.constant.catalog.SaleStatus;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Component
@RequiredArgsConstructor
public class BingoDataReader {

    private static final String BOOK_COLUMNS = """
            s.maSach, t.maTuaSach, t.tenSach, c.maCH, u.maND, d.maDM, t.tacGia, t.soTrang, t.namXuatBan,
            %s, t.trinhDo, t.nhanMucDich
            """;

    private final EntityManager entityManager;

    public List<BookFacts> catalog() {
        return entityManager.createQuery("select " + BOOK_COLUMNS.formatted("s.giaBan") + """
                        from Book s join s.tuaSach t join t.danhMuc d join s.cuaHang c join c.chuShop u
                        where s.trangThaiDuyet = :duyet and s.trangThaiBan = :ban and s.soLuongTon > 0
                          and c.trangThaiDuyet = :duyet and t.trangThaiBan = :ban and d.trangThaiBan = :ban
                        order by s.maSach
                        """, Object[].class)
                .setParameter("duyet", ApprovalStatus.DA_DUYET.name())
                .setParameter("ban", SaleStatus.DANG_BAN.name())
                .getResultList().stream()
                .map(row -> book(row, 0))
                .toList();
    }

    public List<BookFacts> catalogFor(Integer maND) {
        return catalog().stream().filter(b -> !Objects.equals(b.maChuShop(), maND)).toList();
    }

    public PurchaseHistory history(Integer maND, LocalDateTime tuNgay) {
        return new PurchaseHistory(entityManager.createQuery("select i.maCTDH, o.maDHCH, o.trangThaiDonHang, "
                        + "p.ngayTao, o.ngayGiao, o.ngayHuy, o.ngayHoanTra, " + BOOK_COLUMNS.formatted("i.donGia") + """
                        from OrderItem i join i.donHangCuaHang o join o.donHang p
                        join i.sach s join s.tuaSach t join t.danhMuc d join s.cuaHang c join c.chuShop u
                        where p.nguoiMua.maND = :maND and p.ngayTao >= :tuNgay
                          and not exists (select b.maTui from MysteryBag b
                                          where b.donHangCuaHang.maDHCH = o.maDHCH and b.ngayMo is null)
                        order by i.maCTDH
                        """, Object[].class)
                .setParameter("maND", maND)
                .setParameter("tuNgay", tuNgay)
                .getResultList().stream()
                .map(row -> new PurchaseLine(
                        (Integer) row[0], (Integer) row[1], (String) row[2], (LocalDateTime) row[3],
                        (LocalDateTime) row[4], (LocalDateTime) row[5], (LocalDateTime) row[6], book(row, 7)))
                .toList());
    }

    private static BookFacts book(Object[] row, int from) {
        return new BookFacts(
                (Integer) row[from], (Integer) row[from + 1], (String) row[from + 2], (Integer) row[from + 3],
                (Integer) row[from + 4], (Integer) row[from + 5], (String) row[from + 6], (Integer) row[from + 7],
                (Integer) row[from + 8], (BigDecimal) row[from + 9], (ReadingLevel) row[from + 10],
                (String) row[from + 11]);
    }
}
