package com.bookloop.repository.mystery;

import com.bookloop.entity.mystery.MysteryBag;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MysteryBagRepository extends JpaRepository<MysteryBag, Integer> {

    Optional<MysteryBag> findByDonHangCuaHang_MaDHCH(Integer maDHCH);

    List<MysteryBag> findAllByDonHangCuaHang_MaDHCHIn(Collection<Integer> maDHCHs);

    @Query("""
            select b from MysteryBag b
            join fetch b.donHangCuaHang o join fetch o.cuaHang join fetch o.donHang d join fetch d.nguoiMua
            order by b.maTui desc
            """)
    List<MysteryBag> findLatest(Pageable pageable);

    @Query("select count(b) from MysteryBag b where b.donHangCuaHang.trangThaiDonHang in :trangThais")
    long countByStatus(@Param("trangThais") Collection<String> trangThais);

    @Query("select coalesce(sum(b.giaTui), 0) from MysteryBag b where b.donHangCuaHang.trangThaiDonHang = :trangThai")
    BigDecimal sumPrice(@Param("trangThai") String trangThai);

    @Query("""
            select coalesce(sum(b.donHangCuaHang.commissionTien), 0) from MysteryBag b
            where b.donHangCuaHang.trangThaiDonHang = :trangThai
            """)
    BigDecimal sumCommission(@Param("trangThai") String trangThai);

    @Query("""
            select count(r) from ReturnRequest r
            where r.trangThai in :trangThais
              and exists (select b.maTui from MysteryBag b where b.donHangCuaHang = r.donHangCuaHang)
            """)
    long countIssues(@Param("trangThais") Collection<String> trangThais);
}
