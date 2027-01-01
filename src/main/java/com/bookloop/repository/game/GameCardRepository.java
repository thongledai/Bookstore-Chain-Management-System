package com.bookloop.repository.game;

import com.bookloop.constant.game.CardStatus;
import com.bookloop.entity.game.GameCard;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface GameCardRepository extends JpaRepository<GameCard, Integer> {

    List<GameCard> findAllByBangGoc_MaBang(Integer maBang);

    @Query("""
            select t from GameCard t left join fetch t.nguoiTang
            where t.chuThe.maND = :maND and t.trangThai = :trangThai and t.bangGoc.mua.maMua = :maMua
            order by t.maThe
            """)
    List<GameCard> findOwned(
            @Param("maND") Integer maND, @Param("trangThai") CardStatus trangThai, @Param("maMua") Integer maMua);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from GameCard t where t.maThe = :maThe")
    Optional<GameCard> findByIdForUpdate(@Param("maThe") Integer maThe);
}
