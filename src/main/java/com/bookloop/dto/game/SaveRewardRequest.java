package com.bookloop.dto.game;

import com.bookloop.constant.game.RewardType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record SaveRewardRequest(
        @NotNull(message = "Vui lòng nhập số ô khó")
        @Min(value = 0, message = "Số ô khó từ 0 đến 4")
        @Max(value = 4, message = "Số ô khó từ 0 đến 4")
        Integer soOKho,
        @NotNull(message = "Vui lòng chọn loại thưởng")
        RewardType loai,
        @NotBlank(message = "Vui lòng nhập tên phần thưởng")
        @Size(max = 150, message = "Tên phần thưởng tối đa 150 ký tự")
        String ten,
        @NotNull(message = "Vui lòng nhập giá trị")
        @DecimalMin(value = "1000", message = "Giá trị từ 1.000 đ")
        @DecimalMax(value = "10000000", message = "Giá trị tối đa 10.000.000 đ")
        BigDecimal giaTri,
        @NotNull(message = "Vui lòng nhập giá trị đơn tối thiểu")
        @DecimalMin(value = "0", message = "Đơn tối thiểu không được âm")
        @DecimalMax(value = "100000000", message = "Đơn tối thiểu quá lớn")
        BigDecimal donToiThieu,
        @NotNull(message = "Vui lòng nhập số ngày dùng")
        @Min(value = 1, message = "Số ngày dùng từ 1 đến 365")
        @Max(value = 365, message = "Số ngày dùng từ 1 đến 365")
        Integer soNgayHan,
        boolean dangDung
) {
}
