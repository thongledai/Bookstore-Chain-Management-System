package com.bookloop.service.game;

import com.bookloop.constant.catalog.ReadingLevel;

import java.math.BigDecimal;

public record BookFacts(
        Integer maSach,
        Integer maTuaSach,
        String tenSach,
        Integer maCH,
        Integer maChuShop,
        Integer maDM,
        String tacGia,
        Integer soTrang,
        Integer namXuatBan,
        BigDecimal gia,
        ReadingLevel trinhDo,
        String mucDich
) {
}
