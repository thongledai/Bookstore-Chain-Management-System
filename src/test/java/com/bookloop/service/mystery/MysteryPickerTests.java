package com.bookloop.service.mystery;

import com.bookloop.entity.mystery.MysteryConfig;
import com.bookloop.service.mystery.MysteryPicker.Candidate;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MysteryPickerTests {

    private static final long TOI_THIEU = 100_000;
    private static final long TOI_DA = 150_000;

    @Test
    void tuiLuonHopLeKhiCoCachGhep() {
        for (int seed = 0; seed < 3000; seed++) {
            Random random = new Random(seed);
            List<Candidate> sach = randomBooks(random);
            Optional<List<Candidate>> tui = MysteryPicker.pick(sach, TOI_THIEU, TOI_DA, random);
            assertEquals(existsByBruteForce(sach), tui.isPresent());
            tui.ifPresent(MysteryPickerTests::assertValid);
        }
    }

    @Test
    void khongGhepSachCuaHaiCuaHang() {
        List<Candidate> sach = List.of(new Candidate(1, 1, 1, 60_000), new Candidate(2, 2, 2, 60_000));
        assertTrue(MysteryPicker.pick(sach, TOI_THIEU, TOI_DA, new Random(1)).isEmpty());
    }

    @Test
    void khongLapTuaTrongTui() {
        List<Candidate> sach = List.of(new Candidate(1, 7, 1, 60_000), new Candidate(2, 7, 1, 60_000));
        assertTrue(MysteryPicker.pick(sach, TOI_THIEU, TOI_DA, new Random(1)).isEmpty());
    }

    @Test
    void nhanGiaTriOHaiDauKhoang() {
        assertTrue(MysteryPicker.pick(List.of(new Candidate(1, 1, 1, 100_000)), TOI_THIEU, TOI_DA, new Random(1)).isPresent());
        assertTrue(MysteryPicker.pick(List.of(new Candidate(1, 1, 1, 150_000)), TOI_THIEU, TOI_DA, new Random(1)).isPresent());
        assertTrue(MysteryPicker.pick(List.of(new Candidate(1, 1, 1, 99_999)), TOI_THIEU, TOI_DA, new Random(1)).isEmpty());
        assertTrue(MysteryPicker.pick(List.of(new Candidate(1, 1, 1, 150_001)), TOI_THIEU, TOI_DA, new Random(1)).isEmpty());
        assertTrue(MysteryPicker.pick(List.of(), TOI_THIEU, TOI_DA, new Random(1)).isEmpty());
    }

    @Test
    void nhieuLanChonRaNhieuTuiKhacNhau() {
        List<Candidate> sach = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            sach.add(new Candidate(i, i, 1, 40_000 + i * 3_000L));
        }
        Random random = new Random(5);
        Set<Integer> daRa = new HashSet<>();
        for (int i = 0; i < 300; i++) {
            MysteryPicker.pick(sach, TOI_THIEU, TOI_DA, random).orElseThrow().forEach(s -> daRa.add(s.maSach()));
        }
        assertEquals(10, daRa.size());
    }

    @Test
    void chiaTienKhopGiaTui() {
        List<BigDecimal> phan = MysteryPicker.splitPrice(BigDecimal.valueOf(100_000),
                List.of(BigDecimal.valueOf(33_000), BigDecimal.valueOf(47_000), BigDecimal.valueOf(29_000)));
        assertEquals(0, BigDecimal.valueOf(100_000).compareTo(phan.stream().reduce(BigDecimal.ZERO, BigDecimal::add)));
        assertTrue(phan.stream().allMatch(p -> p.signum() > 0));
    }

    @Test
    void giaTriToiThieuKhongBaoGioThapHonGiaTui() {
        MysteryConfig cu = MysteryConfig.builder().giaTui(BigDecimal.valueOf(100_000))
                .giaTriToiThieu(BigDecimal.valueOf(80_000)).giaTriToiDa(BigDecimal.valueOf(150_000)).build();
        assertEquals(BigDecimal.valueOf(100_000), cu.getGiaTriToiThieu());
        assertEquals(BigDecimal.valueOf(100_000), MysteryConfigService.macDinh().getGiaTriToiThieu());
    }

    private static void assertValid(List<Candidate> tui) {
        long tong = tui.stream().mapToLong(Candidate::gia).sum();
        assertTrue(tong >= TOI_THIEU && tong <= TOI_DA);
        assertEquals(1, tui.stream().map(Candidate::maCH).distinct().count());
        assertEquals(tui.size(), tui.stream().map(Candidate::maTuaSach).distinct().count());
    }

    private static List<Candidate> randomBooks(Random random) {
        List<Candidate> sach = new ArrayList<>();
        int soSach = random.nextInt(9);
        for (int i = 1; i <= soSach; i++) {
            sach.add(new Candidate(i, i, 1 + random.nextInt(3), (1 + random.nextInt(170)) * 1_000L));
        }
        return sach;
    }

    private static boolean existsByBruteForce(List<Candidate> sach) {
        return sach.stream().collect(Collectors.groupingBy(Candidate::maCH)).values().stream().anyMatch(keSach -> {
            for (int chon = 1; chon < 1 << keSach.size(); chon++) {
                long tong = 0;
                for (int i = 0; i < keSach.size(); i++) {
                    tong += (chon >> i & 1) * keSach.get(i).gia();
                }
                if (tong >= TOI_THIEU && tong <= TOI_DA) {
                    return true;
                }
            }
            return false;
        });
    }
}
