package com.bookloop.service.game;

import com.bookloop.constant.game.TaskLevel;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.IntStream;

public final class BingoBoardRules {

    public static final int CANH = 5;
    public static final int SO_O = CANH * CANH;
    public static final int O_DAU = SO_O / 2;
    public static final int SO_O_MOI_THE = 3;
    public static final int THANG_MOI_MUA = 3;
    public static final List<List<Integer>> DUONG = lines();

    private BingoBoardRules() {
    }

    public static List<TaskLevel> layout(Random random) {
        List<TaskLevel> rest = new ArrayList<>();
        for (TaskLevel level : TaskLevel.values()) {
            rest.addAll(Collections.nCopies(level.getSoO(), level));
        }
        rest.remove(TaskLevel.DE);
        Collections.shuffle(rest, random);
        rest.add(O_DAU, TaskLevel.DE);
        return rest;
    }

    public static List<Integer> opensAfter(int viTri) {
        List<Integer> result = new ArrayList<>();
        int hang = viTri / CANH;
        int cot = viTri % CANH;
        if (hang > 0) {
            result.add(viTri - CANH);
        }
        if (hang < CANH - 1) {
            result.add(viTri + CANH);
        }
        if (cot > 0) {
            result.add(viTri - 1);
        }
        if (cot < CANH - 1) {
            result.add(viTri + 1);
        }
        return result;
    }

    public static boolean lineDone(int duong, Set<Integer> daXong) {
        return daXong.containsAll(DUONG.get(duong));
    }

    public static LocalDateTime seasonStart(LocalDateTime time) {
        int month = (time.getMonthValue() - 1) / THANG_MOI_MUA * THANG_MOI_MUA + 1;
        return LocalDateTime.of(time.getYear(), month, 1, 0, 0);
    }

    public static LocalDateTime seasonEnd(LocalDateTime start) {
        return start.plusMonths(THANG_MOI_MUA);
    }

    public static String seasonName(LocalDateTime start) {
        return "Mùa " + ((start.getMonthValue() - 1) / THANG_MOI_MUA + 1) + "/" + start.getYear();
    }

    private static List<List<Integer>> lines() {
        List<List<Integer>> lines = new ArrayList<>();
        for (int i = 0; i < CANH; i++) {
            int line = i;
            lines.add(IntStream.range(0, CANH).mapToObj(k -> line * CANH + k).toList());
        }
        for (int i = 0; i < CANH; i++) {
            int line = i;
            lines.add(IntStream.range(0, CANH).mapToObj(k -> k * CANH + line).toList());
        }
        lines.add(IntStream.range(0, CANH).mapToObj(k -> k * (CANH + 1)).toList());
        lines.add(IntStream.range(0, CANH).mapToObj(k -> (k + 1) * (CANH - 1)).toList());
        return List.copyOf(lines);
    }
}
