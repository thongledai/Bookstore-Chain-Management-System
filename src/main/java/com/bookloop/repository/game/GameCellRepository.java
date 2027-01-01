package com.bookloop.repository.game;

import com.bookloop.entity.game.GameCell;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GameCellRepository extends JpaRepository<GameCell, Integer> {

    boolean existsByViTriAndDaMoFalse(Integer viTri);

    List<GameCell> findAllByBang_MaBangOrderByViTriAsc(Integer maBang);
}
