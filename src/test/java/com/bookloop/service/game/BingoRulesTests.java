package com.bookloop.service.game;

import com.bookloop.constant.game.TaskCondition;
import com.bookloop.constant.game.TaskLevel;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BingoRulesTests {

    private static final LocalDateTime NGAY = LocalDateTime.of(2027, 2, 10, 9, 0);

    @Test
    void bangCoDungSoOMoiCap() {
        for (int seed = 0; seed < 200; seed++) {
            List<TaskLevel> layout = BingoBoardRules.layout(new Random(seed));
            assertEquals(25, layout.size());
            for (TaskLevel level : TaskLevel.values()) {
                assertEquals(level.getSoO(), layout.stream().filter(l -> l == level).count());
            }
            assertEquals(TaskLevel.DE, layout.get(BingoBoardRules.O_DAU));
        }
    }

    @Test
    void xongMotOThiMoCacOSatCanh() {
        assertEquals(Set.of(7, 11, 13, 17), Set.copyOf(BingoBoardRules.opensAfter(BingoBoardRules.O_DAU)));
        assertEquals(Set.of(1, 5), Set.copyOf(BingoBoardRules.opensAfter(0)));
        assertEquals(Set.of(23, 19), Set.copyOf(BingoBoardRules.opensAfter(24)));
    }

    @Test
    void coMuoiHaiDuong() {
        assertEquals(12, BingoBoardRules.DUONG.size());
        assertTrue(BingoBoardRules.lineDone(10, Set.of(0, 6, 12, 18, 24)));
        assertTrue(BingoBoardRules.lineDone(11, Set.of(4, 8, 12, 16, 20)));
        assertFalse(BingoBoardRules.lineDone(0, Set.of(0, 1, 2, 3)));
    }

    @Test
    void muaKeoDaiBaThang() {
        assertEquals(LocalDateTime.of(2027, 1, 1, 0, 0), BingoBoardRules.seasonStart(NGAY));
        assertEquals(LocalDateTime.of(2026, 10, 1, 0, 0),
                BingoBoardRules.seasonStart(LocalDateTime.of(2026, 12, 31, 23, 59)));
    }

    @Test
    void shopMoiXetTaiLucDatDon() {
        PurchaseLine truoc = line(1, 1, NGAY.minusDays(1), null);
        PurchaseLine sau = line(2, 2, NGAY, null);
        PurchaseHistory history = new PurchaseHistory(List.of(truoc, sau));
        assertTrue(shopMoi(history, truoc));
        assertFalse(shopMoi(history, sau));
    }

    @Test
    void donDaHuyTruocDoHoacMuaTruocKhongTinhLaDaMua() {
        PurchaseLine sau = line(2, 2, NGAY, null);
        assertTrue(shopMoi(new PurchaseHistory(List.of(
                line(1, 1, NGAY.minusDays(2), NGAY.minusDays(1)), sau)), sau));
        assertFalse(shopMoi(new PurchaseHistory(List.of(
                line(1, 1, NGAY.minusDays(2), NGAY.plusDays(1)), sau)), sau));
        assertTrue(shopMoi(new PurchaseHistory(List.of(
                line(1, 1, LocalDateTime.of(2026, 12, 31, 9, 0), null), sau)), sau));
    }

    private static boolean shopMoi(PurchaseHistory history, PurchaseLine line) {
        TaskSpec task = new TaskSpec("Shop mới", TaskCondition.SHOP_MOI, "", TaskLevel.VUA);
        return BingoTaskRules.matches(task, line.sach(), history.luc(line));
    }

    private static PurchaseLine line(int maCTDH, int maDHCH, LocalDateTime ngayDat, LocalDateTime ngayHuy) {
        BookFacts book = new BookFacts(maCTDH, maCTDH, "Sách", 1, 9, 1, "Tác giả", 150, 2020,
                BigDecimal.valueOf(90_000), null, null);
        return new PurchaseLine(maCTDH, maDHCH, "DA_GIAO", ngayDat, ngayDat, ngayHuy, null, book);
    }
}
