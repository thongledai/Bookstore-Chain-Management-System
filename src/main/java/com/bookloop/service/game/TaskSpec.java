package com.bookloop.service.game;

import com.bookloop.constant.game.TaskCondition;
import com.bookloop.constant.game.TaskLevel;
import com.bookloop.entity.game.GameCell;
import com.bookloop.entity.game.GameTask;

public record TaskSpec(String tieuDe, TaskCondition loai, String giaTri, TaskLevel cap) {

    public static TaskSpec of(GameTask task) {
        return new TaskSpec(task.getTieuDe(), task.getLoai(), task.getGiaTri(), task.getCap());
    }

    public static TaskSpec of(GameCell cell) {
        return new TaskSpec(cell.getTieuDe(), cell.getLoai(), cell.getGiaTri(), cell.getCap());
    }

    public String key() {
        return loai + ":" + giaTri;
    }
}
