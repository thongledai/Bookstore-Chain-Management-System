package com.bookloop.service.catalog;

import com.bookloop.constant.catalog.ReadingLevel;
import com.bookloop.constant.catalog.ReadingPurpose;
import com.bookloop.dto.catalog.BookNeedRequest;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class BookNeedMatcher {

    static final int DIEM_MUC_DICH = 40;
    static final int DIEM_TRINH_DO = 25;
    static final int DIEM_THOI_GIAN = 20;
    static final int DIEM_GIA = 15;

    private static final BigDecimal GIA_GAN_DUOI = new BigDecimal("0.8");
    private static final BigDecimal GIA_GAN_TREN = new BigDecimal("1.2");

    private BookNeedMatcher() {
    }

    public record Nhan(Set<ReadingPurpose> mucDich, ReadingLevel trinhDo, Integer soTrang, BigDecimal gia) {
    }

    public record KetQua(int doHop, List<String> hop, List<String> chuaHop) {
    }

    private static final class BangDiem {
        private int dat;
        private int tong;
        private final List<String> hop = new ArrayList<>();
        private final List<String> chuaHop = new ArrayList<>();

        void du(int diem, String lyDo) {
            tong += 2 * diem;
            dat += 2 * diem;
            hop.add(lyDo);
        }

        void thieu(int diem, boolean nuaDiem, String lyDo) {
            tong += 2 * diem;
            dat += nuaDiem ? diem : 0;
            chuaHop.add(lyDo);
        }

        KetQua ketQua() {
            return new KetQua(tong == 0 ? 0 : Math.round(dat * 100f / tong), List.copyOf(hop), List.copyOf(chuaHop));
        }
    }

    public static KetQua cham(BookNeedRequest nhuCau, Nhan sach) {
        BangDiem diem = new BangDiem();
        chamMucDich(nhuCau, sach, diem);
        chamTrinhDo(nhuCau, sach, diem);
        chamThoiGian(nhuCau, sach, diem);
        chamGia(nhuCau, sach, diem);
        return diem.ketQua();
    }

    public static String uocLuong(Nhan sach, Integer phutMoiNgay) {
        if (sach.soTrang() == null) {
            return null;
        }
        String tong = "Khoảng " + doDai(phutDoc(sach)) + " đọc";
        return phutMoiNgay == null ? tong
                : tong + ", mỗi ngày " + doDai(phutMoiNgay) + " là xong trong " + soNgay(sach, phutMoiNgay) + " ngày";
    }

    static int trangMoiGio(ReadingLevel trinhDo) {
        if (trinhDo == null) {
            return 30;
        }
        return switch (trinhDo) {
            case CO_BAN -> 40;
            case TRUNG_BINH -> 30;
            case CHUYEN_SAU -> 20;
        };
    }

    static int phutDoc(Nhan sach) {
        return Math.ceilDiv(sach.soTrang() * 60, trangMoiGio(sach.trinhDo()));
    }

    static int soNgay(Nhan sach, int phutMoiNgay) {
        return Math.ceilDiv(phutDoc(sach), phutMoiNgay);
    }

    private static void chamMucDich(BookNeedRequest nhuCau, Nhan sach, BangDiem diem) {
        if (nhuCau.mucDich() == null) {
            return;
        }
        String mucDich = nhuCau.mucDich().getNhan().toLowerCase();
        if (sach.mucDich().contains(nhuCau.mucDich())) {
            diem.du(DIEM_MUC_DICH, "Hợp để " + mucDich);
        } else {
            diem.thieu(DIEM_MUC_DICH, false, "Không hẳn là sách để " + mucDich);
        }
    }

    private static void chamTrinhDo(BookNeedRequest nhuCau, Nhan sach, BangDiem diem) {
        if (nhuCau.trinhDo() == null) {
            return;
        }
        if (sach.trinhDo() == null) {
            diem.thieu(DIEM_TRINH_DO, false, "Chưa rõ độ khó");
            return;
        }
        int lech = sach.trinhDo().ordinal() - nhuCau.trinhDo().ordinal();
        if (lech == 0) {
            diem.du(DIEM_TRINH_DO, "Đúng độ sâu bạn muốn");
        } else {
            boolean gan = Math.abs(lech) == 1;
            diem.thieu(DIEM_TRINH_DO, gan, (lech > 0 ? "Khó" : "Nhẹ") + " hơn ý bạn " + (gan ? "một chút" : "khá nhiều"));
        }
    }

    private static void chamThoiGian(BookNeedRequest nhuCau, Nhan sach, BangDiem diem) {
        if (nhuCau.thoiGian() == null || nhuCau.phutMoiNgay() == null) {
            return;
        }
        if (sach.soTrang() == null) {
            diem.thieu(DIEM_THOI_GIAN, false, "Chưa rõ số trang");
            return;
        }
        int quyThoiGian = nhuCau.phutMoiNgay() * nhuCau.thoiGian().getSoNgay();
        int canDoc = phutDoc(sach);
        if (canDoc <= quyThoiGian) {
            diem.du(DIEM_THOI_GIAN, "Đọc kịp trong " + nhuCau.thoiGian().getNhan());
        } else {
            diem.thieu(DIEM_THOI_GIAN, canDoc * 4L <= quyThoiGian * 5L,
                    "Khó đọc xong trong " + nhuCau.thoiGian().getNhan());
        }
    }

    private static void chamGia(BookNeedRequest nhuCau, Nhan sach, BangDiem diem) {
        if (!nhuCau.coKhoangGia()) {
            return;
        }
        BigDecimal gia = sach.gia();
        BigDecimal tu = nhuCau.giaTu();
        BigDecimal den = nhuCau.giaDen();
        if (tu != null && gia.compareTo(tu) < 0) {
            diem.thieu(DIEM_GIA, gia.compareTo(tu.multiply(GIA_GAN_DUOI)) >= 0, "Rẻ hơn khoảng giá bạn chọn");
        } else if (den != null && gia.compareTo(den) > 0) {
            diem.thieu(DIEM_GIA, gia.compareTo(den.multiply(GIA_GAN_TREN)) <= 0, "Đắt hơn khoảng giá bạn chọn");
        } else {
            diem.du(DIEM_GIA, "Vừa khoảng giá bạn chọn");
        }
    }

    private static String doDai(int phut) {
        if (phut < 60) {
            return phut + " phút";
        }
        BigDecimal nuaTieng = BigDecimal.valueOf(phut).divide(BigDecimal.valueOf(30), 0, RoundingMode.HALF_UP);
        String gio = nuaTieng.divide(BigDecimal.valueOf(2)).stripTrailingZeros().toPlainString();
        return gio.replace('.', ',') + " tiếng";
    }
}
