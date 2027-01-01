package com.bookloop.service.membership;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public final class MembershipRules {

    public static final int SO_FREESHIP = 3;
    public static final int SO_VOUCHER = 2;
    public static final BigDecimal GIA_TRI_VOUCHER = BigDecimal.valueOf(10_000);
    public static final BigDecimal FREESHIP_TOAN_PHAN = BigDecimal.valueOf(1_000_000);
    public static final int GIO_GIU_SACH = 24;
    public static final int SO_SACH_CHO_TOI_DA = 10;

    private MembershipRules() {
    }

    public static LocalDateTime periodStart(LocalDateTime bayGio, LocalDateTime ketThucGanNhat) {
        LocalDateTime now = bayGio.truncatedTo(ChronoUnit.SECONDS);
        return ketThucGanNhat != null && ketThucGanNhat.isAfter(now) ? ketThucGanNhat : now;
    }

    public static int monthIndex(LocalDateTime batDau, int soThang, LocalDateTime luc) {
        int thang = 0;
        while (thang < soThang - 1 && !batDau.plusMonths(thang + 1L).isAfter(luc)) {
            thang++;
        }
        return thang;
    }

    public static LocalDateTime holdUntil(LocalDateTime bayGio, LocalDateTime hetHoiVien) {
        LocalDateTime han = bayGio.plusHours(GIO_GIU_SACH);
        return han.isBefore(hetHoiVien) ? han : hetHoiVien;
    }
}
