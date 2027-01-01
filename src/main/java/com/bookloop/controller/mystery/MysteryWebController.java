package com.bookloop.controller.mystery;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class MysteryWebController {

    @GetMapping("/tui-mu")
    public String mysteryPage() {
        return "mystery";
    }

    @GetMapping("/store/mystery")
    public String shopPage() {
        return "store-mystery";
    }

    @GetMapping("/management/mystery")
    public String managementPage() {
        return "management/mystery";
    }
}
