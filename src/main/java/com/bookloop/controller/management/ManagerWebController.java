package com.bookloop.controller.management;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Các trang của Quản lý. HTML ai mở cũng được, dữ liệu mới cần quyền (/api/management/**).
 * Kiểm duyệt, Vận chuyển và Thanh toán vẫn nằm ở controller riêng của từng phần.
 */
@Controller
public class ManagerWebController {

    @GetMapping({"/management", "/management/overview"})
    public String overview() {
        return "management/overview";
    }

    @GetMapping("/management/stats")
    public String stats() {
        return "management/stats";
    }

    @GetMapping("/management/profile")
    public String profile() {
        return "management/profile";
    }

    @GetMapping("/management/commissions")
    public String commissions() {
        return "management/commissions";
    }
}
