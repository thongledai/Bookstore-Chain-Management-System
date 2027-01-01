package com.bookloop.service.payment;

import com.bookloop.config.payment.PaymentProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;

/**
 * Kiểm chữ ký Casso Webhook V2, làm theo code mẫu của họ
 * (github.com/CassoHQ/casso-webhook-v2-verify-signature):
 *
 *   header     X-Casso-Signature: t=<thời gian>,v1=<chữ ký hex>
 *   chuỗi ký   t + "." + JSON đã sắp khóa theo ABC (cả đối tượng lồng bên trong)
 *   chữ ký     HMAC-SHA512(chuỗi ký, khóa bảo mật)
 *
 * Ai cũng gọi được webhook này nên phải đúng chữ ký mới tin.
 */
@Component
@RequiredArgsConstructor
public class CassoSignatureVerifier {

    private static final String THUAT_TOAN = "HmacSHA512";

    // Dùng mapper riêng vì chuỗi JSON dựng lại phải giống hệt chuỗi Casso đã ký.
    // BigDecimal để "1500.50" không bị biến thành "1500.5".
    private static final JsonMapper MAPPER = JsonMapper.builder()
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
            .build();

    private final PaymentProperties properties;

    public boolean isValid(String header, String noiDung) {
        String khoa = properties.getCasso().getChecksumKey();
        if (khoa == null || khoa.isBlank() || header == null || noiDung == null) {
            return false;
        }

        String thoiGian = null;
        String chuKy = null;
        for (String phan : header.split(",")) {
            String p = phan.trim();
            if (p.startsWith("t=")) {
                thoiGian = p.substring(2);
            } else if (p.startsWith("v1=")) {
                chuKy = p.substring(3);
            }
        }
        if (thoiGian == null || thoiGian.isBlank() || chuKy == null || chuKy.isBlank()) {
            return false;
        }

        try {
            byte[] mongDoi = computeSignature(khoa, thoiGian, noiDung).getBytes(StandardCharsets.UTF_8);
            byte[] nhanDuoc = chuKy.trim().toLowerCase().getBytes(StandardCharsets.UTF_8);
            // So sánh kiểu này thì không đoán được chữ ký qua thời gian phản hồi
            return MessageDigest.isEqual(mongDoi, nhanDuoc);
        } catch (RuntimeException | GeneralSecurityException ex) {
            return false;
        }
    }

    /** Để public cho script giả lập và test dùng */
    public static String computeSignature(String khoa, String thoiGian, String noiDung) throws GeneralSecurityException {
        Object duLieu = sapXep(MAPPER.readValue(noiDung, Object.class));
        String chuoiKy = thoiGian + "." + MAPPER.writeValueAsString(duLieu);

        Mac mac = Mac.getInstance(THUAT_TOAN);
        mac.init(new SecretKeySpec(khoa.getBytes(StandardCharsets.UTF_8), THUAT_TOAN));
        return HexFormat.of().formatHex(mac.doFinal(chuoiKy.getBytes(StandardCharsets.UTF_8)));
    }

    // Giống code mẫu: chỉ sắp khóa của object, mảng thì để nguyên thứ tự
    private static Object sapXep(Object giaTri) {
        if (!(giaTri instanceof Map<?, ?> map)) {
            return giaTri;
        }
        TreeMap<String, Object> daSapXep = new TreeMap<>();
        map.forEach((khoa, con) -> daSapXep.put(String.valueOf(khoa), sapXep(con)));
        return daSapXep;
    }
}
