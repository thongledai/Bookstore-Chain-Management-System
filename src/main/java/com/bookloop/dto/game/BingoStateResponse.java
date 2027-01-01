package com.bookloop.dto.game;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record BingoStateResponse(
        Integer maBang,
        String tenMua,
        LocalDateTime ngayBatDau,
        LocalDateTime ngayKetThuc,
        long conLaiGiay,
        List<Cell> cacO,
        List<WaitingBook> sachCho,
        List<Card> cacThe,
        List<Reward> phanThuong,
        List<RewardTier> mucThuong,
        List<Integer> duongXong,
        List<Log> lichSu
) {

    public record Cell(
            int viTri, boolean daMo, boolean daXong, boolean dungJoker,
            String cap, String tieuDe, String nhanNgan, String tenSach
    ) {
    }

    public record WaitingBook(Integer maSB, String tenSach, List<Integer> oPhuHop) {
    }

    public record Card(Integer maThe, String loai, String nguoiTang) {
    }

    public record Reward(
            Integer maPT, int duong, String loai, String ten, String trangThai, String maVoucher,
            LocalDateTime hanDung, boolean daDung, Integer maSach, String tenSach, BigDecimal giaTriVoucher
    ) {
    }

    public record Log(String loai, String noiDung, LocalDateTime thoiGian) {
    }

    public record RewardTier(int soOKho, String ten) {
    }
}
