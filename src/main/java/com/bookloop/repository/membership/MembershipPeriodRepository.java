package com.bookloop.repository.membership;

import com.bookloop.entity.membership.MembershipPeriod;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface MembershipPeriodRepository extends JpaRepository<MembershipPeriod, Integer> {

    Optional<MembershipPeriod> findFirstByMaNDOrderByKetThucDesc(Integer maND);

    boolean existsByMaPhienAndMaGiaoDichCong(Integer maPhien, String maGiaoDichCong);

    boolean existsByMaND(Integer maND);

    @Query("select k from MembershipPeriod k where k.maND = :maND and k.batDau <= :luc and k.ketThuc > :luc")
    Optional<MembershipPeriod> findActive(@Param("maND") Integer maND, @Param("luc") LocalDateTime luc);

    @Query("select distinct k.maND from MembershipPeriod k where k.batDau <= :luc and k.ketThuc > :luc")
    List<Integer> findActiveMemberIds(@Param("luc") LocalDateTime luc);

    @Query("select coalesce(sum(k.gia), 0) from MembershipPeriod k where k.ngayTao >= :tu")
    BigDecimal sumRevenueSince(@Param("tu") LocalDateTime tu);

    @Query("""
            select coalesce(sum(i.soLuong), 0) from OrderItem i
            join i.donHangCuaHang o join o.donHang p
            where p.nguoiMua.maND = :maND and o.trangThaiDonHang = :daGiao
              and exists (select k.maKy from MembershipPeriod k
                          where k.maND = :maND and k.batDau <= o.ngayGiao and k.ketThuc > o.ngayGiao)
            """)
    long countBooks(@Param("maND") Integer maND, @Param("daGiao") String daGiao);
}
