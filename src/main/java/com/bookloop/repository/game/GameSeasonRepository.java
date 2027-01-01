package com.bookloop.repository.game;

import com.bookloop.entity.game.GameSeason;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;

public interface GameSeasonRepository extends JpaRepository<GameSeason, Integer> {

    Optional<GameSeason> findByNgayBatDau(LocalDateTime ngayBatDau);
}
