package com.bookloop.repository.game;

import com.bookloop.entity.game.GameRewardConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GameRewardConfigRepository extends JpaRepository<GameRewardConfig, Integer> {

    List<GameRewardConfig> findAllByDangDungTrueOrderBySoOKhoAscMaCHTAsc();

    List<GameRewardConfig> findAllByOrderBySoOKhoAscMaCHTAsc();
}
