package com.bookloop.dto.catalog;

import com.bookloop.constant.catalog.ReadingDeadline;
import com.bookloop.constant.catalog.ReadingLevel;
import com.bookloop.constant.catalog.ReadingPurpose;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.math.BigDecimal;

public record BookNeedRequest(
        ReadingPurpose mucDich,
        ReadingLevel trinhDo,
        @Min(value = 5, message = "Thời gian đọc mỗi ngày phải từ 5 phút")
        @Max(value = 600, message = "Thời gian đọc mỗi ngày tối đa 600 phút") Integer phutMoiNgay,
        ReadingDeadline thoiGian,
        @DecimalMin(value = "0", message = "Giá không được âm") BigDecimal giaTu,
        @DecimalMin(value = "0", message = "Giá không được âm") BigDecimal giaDen
) {
    public boolean coKhoangGia() {
        return giaTu != null || giaDen != null;
    }

    public boolean trong() {
        return mucDich == null && trinhDo == null && thoiGian == null && !coKhoangGia();
    }
}
