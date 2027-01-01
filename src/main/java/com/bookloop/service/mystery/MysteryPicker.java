package com.bookloop.service.mystery;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

public final class MysteryPicker {

    private static final int SO_SACH_XET_TOI_DA = 200;

    private MysteryPicker() {
    }

    public record Candidate(Integer maSach, Integer maTuaSach, Integer maCH, long gia) {
    }

    public static Optional<List<Candidate>> pick(Collection<Candidate> sach, long toiThieu, long toiDa, Random random) {
        Map<Integer, List<Candidate>> theoCuaHang = new LinkedHashMap<>();
        sach.stream()
                .filter(s -> s.gia() > 0 && s.gia() <= toiDa)
                .forEach(s -> theoCuaHang.computeIfAbsent(s.maCH(), ma -> new ArrayList<>()).add(s));
        List<List<Candidate>> cuaHangs = new ArrayList<>(theoCuaHang.values());
        Collections.shuffle(cuaHangs, random);
        for (List<Candidate> keSach : cuaHangs) {
            List<Candidate> tui = pickFromShop(keSach, toiThieu, toiDa, random);
            if (!tui.isEmpty()) {
                return Optional.of(tui);
            }
        }
        return Optional.empty();
    }

    private static List<Candidate> pickFromShop(List<Candidate> keSach, long toiThieu, long toiDa, Random random) {
        List<Candidate> xet = new ArrayList<>(keSach);
        Collections.shuffle(xet, random);
        Set<Integer> tuaDaCo = new HashSet<>();
        xet.removeIf(s -> !tuaDaCo.add(s.maTuaSach()));
        if (xet.size() > SO_SACH_XET_TOI_DA) {
            xet = xet.subList(0, SO_SACH_XET_TOI_DA);
        }
        long donVi = xet.stream().mapToLong(Candidate::gia).reduce(0, MysteryPicker::gcd);
        int tran = Math.toIntExact(toiDa / donVi);
        int san = Math.toIntExact((toiThieu + donVi - 1) / donVi);

        List<BitSet> ghepDuoc = new ArrayList<>();
        BitSet tong = new BitSet();
        tong.set(0);
        ghepDuoc.add(tong);
        for (Candidate s : xet) {
            BitSet tiep = (BitSet) tong.clone();
            int gia = Math.toIntExact(s.gia() / donVi);
            for (int i = tong.nextSetBit(0); i >= 0 && i + gia <= tran; i = tong.nextSetBit(i + 1)) {
                tiep.set(i + gia);
            }
            tong = tiep;
            ghepDuoc.add(tong);
        }

        int[] dich = tong.stream().filter(t -> t >= san && t <= tran).toArray();
        if (dich.length == 0) {
            return List.of();
        }
        int conLai = dich[random.nextInt(dich.length)];
        List<Candidate> tui = new ArrayList<>();
        for (int i = xet.size() - 1; i >= 0 && conLai > 0; i--) {
            int gia = Math.toIntExact(xet.get(i).gia() / donVi);
            boolean layDuoc = gia <= conLai && ghepDuoc.get(i).get(conLai - gia);
            boolean boDuoc = ghepDuoc.get(i).get(conLai);
            if (layDuoc && (!boDuoc || random.nextBoolean())) {
                tui.add(xet.get(i));
                conLai -= gia;
            }
        }
        return tui;
    }

    public static List<BigDecimal> splitPrice(BigDecimal giaTui, List<BigDecimal> giaSach) {
        BigDecimal tong = giaSach.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        List<BigDecimal> phan = new ArrayList<>();
        BigDecimal daChia = BigDecimal.ZERO;
        for (int i = 0; i < giaSach.size(); i++) {
            BigDecimal tien = i == giaSach.size() - 1 ? giaTui.subtract(daChia)
                    : giaTui.multiply(giaSach.get(i)).divide(tong, 0, RoundingMode.DOWN);
            phan.add(tien);
            daChia = daChia.add(tien);
        }
        return phan;
    }

    private static long gcd(long a, long b) {
        return b == 0 ? a : gcd(b, a % b);
    }
}
