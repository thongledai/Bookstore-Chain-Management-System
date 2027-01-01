package com.bookloop.repository.membership;

import com.bookloop.entity.membership.GiftMilestone;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface GiftMilestoneRepository extends JpaRepository<GiftMilestone, Integer> {

    List<GiftMilestone> findAllByOrderBySoCuonAsc();

    Optional<GiftMilestone> findBySoCuon(Integer soCuon);

    @Modifying(flushAutomatically = true)
    @Query("""
            update GiftMilestone m set m.soLuongTon = m.soLuongTon - 1
            where m.maMoc = :maMoc and m.soLuongTon > 0 and m.tenQua is not null
            """)
    int takeGift(@Param("maMoc") Integer maMoc);

    @Modifying(flushAutomatically = true)
    @Query("update GiftMilestone m set m.soLuongTon = m.soLuongTon + 1 where m.maMoc = :maMoc and m.tenQua = :tenQua")
    int returnGift(@Param("maMoc") Integer maMoc, @Param("tenQua") String tenQua);
}
