package com.bookloop.repository.game;

import com.bookloop.entity.game.GameReward;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GameRewardRepository extends JpaRepository<GameReward, Integer> {

    List<GameReward> findAllByBang_MaBangOrderByDuongAsc(Integer maBang);

    Optional<GameReward> findByMaPTAndBang_MaBang(Integer maPT, Integer maBang);
}
