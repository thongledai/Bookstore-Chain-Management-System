package com.bookloop.service.catalog;

import com.bookloop.constant.catalog.ReadingDeadline;
import com.bookloop.constant.catalog.ReadingLevel;
import com.bookloop.constant.catalog.ReadingPurpose;
import com.bookloop.dto.catalog.BookNeedRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BookNeedMatcherTests {

    private static final Set<ReadingPurpose> HOC = Set.of(ReadingPurpose.HOC_TAP);

    private static BookNeedRequest gia(String tu, String den) {
        return new BookNeedRequest(null, null, null, null, tu == null ? null : new BigDecimal(tu),
                den == null ? null : new BigDecimal(den));
    }

    private static BookNeedRequest thoiGian(int phut, ReadingDeadline han) {
        return new BookNeedRequest(null, null, phut, han, null, null);
    }

    private static BookNeedMatcher.Nhan sach(ReadingLevel trinhDo, Integer soTrang, String gia) {
        return new BookNeedMatcher.Nhan(HOC, trinhDo, soTrang, new BigDecimal(gia));
    }

    private static int doHop(BookNeedRequest nhuCau, BookNeedMatcher.Nhan sach) {
        return BookNeedMatcher.cham(nhuCau, sach).doHop();
    }

    @Test
    void khopHetVaGanKhop() {
        var nhuCau = new BookNeedRequest(ReadingPurpose.HOC_TAP, ReadingLevel.CO_BAN, 60, ReadingDeadline.MOT_TUAN,
                new BigDecimal("50000"), new BigDecimal("100000"));
        assertEquals(100, doHop(nhuCau, sach(ReadingLevel.CO_BAN, 280, "100000")));
        assertEquals(70, doHop(nhuCau, sach(ReadingLevel.TRUNG_BINH, 262, "120000")));
        assertEquals(40, doHop(nhuCau, sach(ReadingLevel.CHUYEN_SAU, 176, "120001")));
    }

    @Test
    void thoiGianTheoDoKho() {
        var nhuCau = thoiGian(30, ReadingDeadline.HAI_TUAN);
        assertEquals(100, doHop(nhuCau, sach(ReadingLevel.CO_BAN, 280, "1")));
        assertEquals(0, doHop(nhuCau, sach(ReadingLevel.CHUYEN_SAU, 280, "1")));
        assertEquals(100, doHop(nhuCau, sach(ReadingLevel.CHUYEN_SAU, 140, "1")));
    }

    @Test
    void khoangGiaHaiDau() {
        assertEquals(100, doHop(gia("50000", "150000"), sach(null, null, "50000")));
        assertEquals(50, doHop(gia("50000", "150000"), sach(null, null, "40000")));
        assertEquals(0, doHop(gia("50000", "150000"), sach(null, null, "39999")));
        assertEquals(100, doHop(gia("150000", null), sach(null, null, "900000")));
        assertEquals(100, doHop(gia(null, "50000"), sach(null, null, "1000")));
    }

    @Test
    void cauUocLuong() {
        check("Khoảng 7 tiếng đọc, mỗi ngày 30 phút là xong trong 14 ngày", sach(ReadingLevel.CO_BAN, 280, "1"), 30);
        check("Khoảng 7 tiếng đọc", sach(ReadingLevel.CO_BAN, 280, "1"), null);
        check("Khoảng 45 phút đọc", sach(ReadingLevel.CO_BAN, 30, "1"), null);
        check("Khoảng 1,5 tiếng đọc, mỗi ngày 2 tiếng là xong trong 1 ngày", sach(ReadingLevel.CO_BAN, 60, "1"), 120);
    }

    private static void check(String mongDoi, BookNeedMatcher.Nhan sach, Integer phut) {
        assertEquals(mongDoi, BookNeedMatcher.uocLuong(sach, phut));
    }
}
