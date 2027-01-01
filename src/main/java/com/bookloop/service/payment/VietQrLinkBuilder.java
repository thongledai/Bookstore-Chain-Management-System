package com.bookloop.service.payment;

import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Ghép link ảnh VietQR (vietqr.io, không cần khóa API). Quét vào là có sẵn tài khoản, số tiền và nội dung. */
@Component
public class VietQrLinkBuilder {

    private static final String BASE_URL = "https://img.vietqr.io/image/";

    /** null khi thiếu tài khoản, giao diện dựa vào đó để không hiện mã */
    public String build(String maNganHang, String soTaiKhoan, String tenChuTaiKhoan, BigDecimal soTien, String noiDung) {
        if (trong(maNganHang) || trong(soTaiKhoan) || soTien == null) {
            return null;
        }

        UriComponentsBuilder builder = UriComponentsBuilder
                .fromUriString(BASE_URL + maNganHang.trim() + "-" + soTaiKhoan.trim() + "-compact2.png")
                // Tiền Việt không có số lẻ
                .queryParam("amount", soTien.setScale(0, RoundingMode.HALF_UP).toPlainString())
                .queryParam("addInfo", noiDung == null ? "" : noiDung);

        if (!trong(tenChuTaiKhoan)) {
            builder.queryParam("accountName", tenChuTaiKhoan.trim());
        }

        return builder.encode().build().toUriString();
    }

    private static boolean trong(String value) {
        return value == null || value.isBlank();
    }
}
