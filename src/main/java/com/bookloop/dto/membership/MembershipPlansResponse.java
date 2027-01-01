package com.bookloop.dto.membership;

import java.math.BigDecimal;
import java.util.List;

public record MembershipPlansResponse(boolean nhanChuyenKhoan, List<Plan> goi, List<Integer> moc) {

    public record Plan(Integer maGoi, String ten, Integer soThang, BigDecimal gia) {
    }
}
