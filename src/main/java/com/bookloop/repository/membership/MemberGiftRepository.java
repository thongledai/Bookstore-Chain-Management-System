package com.bookloop.repository.membership;

import com.bookloop.constant.membership.GiftSource;
import com.bookloop.constant.membership.GiftStatus;
import com.bookloop.entity.membership.MemberGift;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MemberGiftRepository extends JpaRepository<MemberGift, Integer> {

    List<MemberGift> findAllByNguoiNhan_MaNDOrderByMaQuaAsc(Integer maND);

    boolean existsByNguoiNhan_MaNDAndKhoa(Integer maND, String khoa);

    boolean existsByNguoiNhan_MaNDAndNguon(Integer maND, GiftSource nguon);

    @Query("select g.nguoiNhan.maND from MemberGift g where g.maQua = :maQua")
    Optional<Integer> findOwnerId(@Param("maQua") Integer maQua);

    @Query("""
            select g.nguoiNhan.maND from MemberGift g
            where g.maMoc = :maMoc and g.tenQua is null and g.trangThai in :trangThais
            order by g.maQua
            """)
    List<Integer> findOwnersWaiting(@Param("maMoc") Integer maMoc, @Param("trangThais") List<GiftStatus> trangThais);

    @Query("select g from MemberGift g join fetch g.nguoiNhan where g.trangThai <> :thuHoi order by g.maQua desc")
    List<MemberGift> findAllForManager(@Param("thuHoi") GiftStatus thuHoi);
}
