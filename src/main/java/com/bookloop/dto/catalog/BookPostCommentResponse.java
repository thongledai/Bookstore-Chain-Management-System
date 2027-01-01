package com.bookloop.dto.catalog;

import java.time.LocalDateTime;

public record BookPostCommentResponse(
        Integer maBinhLuan,
        String ten,
        String avatarUrl,
        boolean laCuaHang,
        String noiDung,
        LocalDateTime ngayTao,
        boolean coTheXoa
) {
}
