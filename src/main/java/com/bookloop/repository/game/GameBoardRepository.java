package com.bookloop.repository.game;

import com.bookloop.entity.game.GameBoard;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface GameBoardRepository extends JpaRepository<GameBoard, Integer> {

    boolean existsByNguoiChoi_MaNDAndMua_NgayBatDau(Integer maND, LocalDateTime ngayBatDau);

    Optional<GameBoard> findByNguoiChoi_MaNDAndMua_MaMua(Integer maND, Integer maMua);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from GameBoard b where b.nguoiChoi.maND = :maND and b.mua.ngayBatDau = :dauMua")
    Optional<GameBoard> findForUpdate(@Param("maND") Integer maND, @Param("dauMua") LocalDateTime dauMua);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from GameBoard b where b.maBang = :maBang")
    Optional<GameBoard> findByIdForUpdate(@Param("maBang") Integer maBang);

    @Query("select b.nguoiChoi.maND from GameBoard b where b.mua.ngayBatDau = :dauMua")
    List<Integer> findPlayerIds(@Param("dauMua") LocalDateTime dauMua);
}
