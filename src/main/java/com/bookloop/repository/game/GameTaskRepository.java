package com.bookloop.repository.game;

import com.bookloop.constant.game.TaskCondition;
import com.bookloop.entity.game.GameTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GameTaskRepository extends JpaRepository<GameTask, Integer> {

    List<GameTask> findAllByDangDungTrue();

    Optional<GameTask> findByLoaiAndGiaTri(TaskCondition loai, String giaTri);
}
