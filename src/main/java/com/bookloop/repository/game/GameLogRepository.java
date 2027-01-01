package com.bookloop.repository.game;

import com.bookloop.entity.game.GameLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GameLogRepository extends JpaRepository<GameLog, Integer> {

    List<GameLog> findTop50ByBang_MaBangOrderByMaLSDesc(Integer maBang);
}
