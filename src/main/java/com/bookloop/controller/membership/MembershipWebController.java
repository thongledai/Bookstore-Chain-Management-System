package com.bookloop.controller.membership;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class MembershipWebController {

    @GetMapping("/hoi-vien")
    public String membershipPage() {
        return "membership";
    }

    @GetMapping("/management/membership")
    public String managementPage() {
        return "management/membership";
    }
}
