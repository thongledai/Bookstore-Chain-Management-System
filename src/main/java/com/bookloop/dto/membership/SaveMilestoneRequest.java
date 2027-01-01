package com.bookloop.dto.membership;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SaveMilestoneRequest(
        @NotNull(message = "Vui lòng nhập số cuốn")
        @Min(value = 1, message = "Số cuốn từ 1 đến 100.000")
        @Max(value = 100000, message = "Số cuốn từ 1 đến 100.000")
        Integer soCuon,
        @Size(max = 200, message = "Tên quà tối đa 200 ký tự")
        String tenQua,
        @Size(max = 1000, message = "Mô tả tối đa 1000 ký tự")
        String moTa,
        @Size(max = 500, message = "Đường dẫn ảnh quá dài")
        @Pattern(regexp = "^$|^https://.+", message = "Đường dẫn ảnh không hợp lệ")
        String hinhAnhUrl,
        @NotNull(message = "Vui lòng nhập số lượng quà")
        @Min(value = 0, message = "Số lượng quà không được âm")
        @Max(value = 1000000, message = "Số lượng quà quá lớn")
        Integer soLuongTon,
        boolean dangDung
) {
}
