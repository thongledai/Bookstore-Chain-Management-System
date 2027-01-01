package com.bookloop.repository.membership;

import com.bookloop.constant.membership.HoldStatus;
import com.bookloop.entity.membership.BookHold;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BookHoldRepository extends JpaRepository<BookHold, Integer> {

    List<BookHold> findAllBySach_MaSachAndTrangThaiOrderByMaGiuAsc(Integer maSach, HoldStatus trangThai);

    List<BookHold> findAllByMaNDAndTrangThaiInOrderByMaGiuDesc(Integer maND, List<HoldStatus> trangThais);

    Optional<BookHold> findFirstByMaNDAndSach_MaSachAndTrangThaiInOrderByMaGiuDesc(
            Integer maND, Integer maSach, List<HoldStatus> trangThais);

    long countByMaNDAndTrangThai(Integer maND, HoldStatus trangThai);

    long countBySach_MaSachAndTrangThaiAndMaGiuLessThanEqual(Integer maSach, HoldStatus trangThai, Integer maGiu);

    boolean existsByMaNDAndSach_MaSachAndTrangThaiAndGiuDenAfter(
            Integer maND, Integer maSach, HoldStatus trangThai, LocalDateTime luc);

    @Query("select distinct g.sach.maSach from BookHold g where g.trangThai = :trangThai and g.giuDen <= :luc")
    List<Integer> findBooksWithExpired(@Param("trangThai") HoldStatus trangThai, @Param("luc") LocalDateTime luc);

    @Query("select distinct s.maSach from BookHold g join g.sach s where g.trangThai = :trangThai and s.soLuongTon > 0")
    List<Integer> findBooksWaitingInStock(@Param("trangThai") HoldStatus trangThai);
}
