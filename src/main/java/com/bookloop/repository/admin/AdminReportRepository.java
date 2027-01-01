package com.bookloop.repository.admin;

import com.bookloop.entity.order.StoreOrder;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Các câu tính báo cáo của admin, để riêng cho đỡ đụng phần đơn hàng */
public interface AdminReportRepository extends Repository<StoreOrder, Integer> {

    /** Cộng theo ngày giao, trong khoảng [tuLuc, denLuc). Ngày không có đơn thì không có dòng. */
    @Query("""
            select cast(d.ngayGiao as LocalDate) as ngay,
                   count(d) as soDon,
                   sum(d.tienHangCH) as gmv,
                   sum(d.commissionTien) as hoaHong
            from StoreOrder d
            where d.trangThaiDonHang = :trangThai
              and d.ngayGiao >= :tuLuc
              and d.ngayGiao < :denLuc
            group by cast(d.ngayGiao as LocalDate)
            """)
    List<DailySales> sumShopOrdersByDeliveryDay(
            @Param("trangThai") String trangThai,
            @Param("tuLuc") LocalDateTime tuLuc,
            @Param("denLuc") LocalDateTime denLuc
    );

    interface DailySales {

        LocalDate getNgay();

        long getSoDon();

        BigDecimal getGmv();

        BigDecimal getHoaHong();
    }
}
