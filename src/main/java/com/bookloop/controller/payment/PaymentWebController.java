package com.bookloop.controller.payment;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Các trang thanh toán, dữ liệu lấy qua API nên HTML để mở */
@Controller
public class PaymentWebController {

    /** Trang quét mã: /payment/pay?maPhien=... */
    @GetMapping("/payment/pay")
    public String payPage() {
        return "payment/pay";
    }

    @GetMapping("/payment/refunds")
    public String refundsPage() {
        return "payment/refunds";
    }

    @GetMapping("/management/payments")
    public String managementPage() {
        return "payment/management";
    }
}
