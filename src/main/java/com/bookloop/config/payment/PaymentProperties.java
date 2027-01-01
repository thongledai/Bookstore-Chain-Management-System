package com.bookloop.config.payment;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Cấu hình chuyển khoản, điền trong .env chứ đừng ghi vào application.properties:
 * PAYMENT_BANK_BIN, PAYMENT_BANK_ACCOUNT_NO, PAYMENT_BANK_ACCOUNT_NAME, PAYMENT_CASSO_CHECKSUM_KEY,
 * PAYMENT_SESSION_MINUTES
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "payment")
public class PaymentProperties {

    private Bank bank = new Bank();

    private Casso casso = new Casso();

    /** Mã QR sống và giữ hàng bao nhiêu phút */
    private int sessionMinutes = 5;

    /** Chưa điền đủ tài khoản thì ẩn luôn lựa chọn chuyển khoản */
    public boolean isEnabled() {
        return coGiaTri(bank.getBin()) && coGiaTri(bank.getAccountNo()) && coGiaTri(bank.getAccountName());
    }

    private static boolean coGiaTri(String value) {
        return value != null && !value.isBlank();
    }

    /** Tài khoản khách chuyển tiền vào */
    @Getter
    @Setter
    public static class Bank {
        /** Mã BIN 6 số của ngân hàng, ví dụ MB là 970422 */
        private String bin;
        private String accountNo;
        private String accountName;
    }

    @Getter
    @Setter
    public static class Casso {
        /** "Key bảo mật" lấy trong phần Webhook V2 của Casso */
        private String checksumKey;
    }
}
