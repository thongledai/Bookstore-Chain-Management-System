package com.bookloop.dto.membership;

import java.time.LocalDateTime;

public record HoldResponse(
        boolean hoiVien,
        String trangThai,
        LocalDateTime giuDen,
        long viTri,
        Integer maSach,
        String tenSach
) {
}
