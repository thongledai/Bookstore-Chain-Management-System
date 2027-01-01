package com.bookloop.dto.game;

import java.math.BigDecimal;
import java.util.List;

public record BingoAdminResponse(
        List<Task> nhiemVu,
        List<Reward> phanThuong,
        List<LevelSummary> tongHop,
        List<Condition> dieuKien,
        List<Option> danhMuc,
        List<Option> trinhDo,
        List<Option> mucDich,
        List<Option> loaiThuong
) {

    public record Task(
            Integer maNV, String tieuDe, String loai, String giaTri, String dienGiai,
            String cap, boolean dangDung, long soSachKhop
    ) {
    }

    public record Reward(
            Integer maCHT, int soOKho, String loai, String ten, BigDecimal giaTri,
            BigDecimal donToiThieu, int soNgayHan, boolean dangDung
    ) {
    }

    public record LevelSummary(String cap, String nhan, int canCo, long lamDuoc) {
    }

    public record Condition(String ma, String nhan, String kieuGiaTri) {
    }

    public record Option(String ma, String nhan) {
    }
}
