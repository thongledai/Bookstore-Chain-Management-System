package com.bookloop.controller.shipping;

import com.bookloop.entity.shipping.ShippingCarrier;
import com.bookloop.service.shipping.ShippingCarrierResolver;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Optional;

@Controller
@RequiredArgsConstructor
public class ShippingWebController {

    private final ShippingCarrierResolver donViResolver;

    /** Hãng vào đây trước, trang tự xem tài khoản của hãng nào rồi chuyển sang /shipping/{maCode} */
    @GetMapping("/shipping")
    public String shippingEntry() {
        return "shipping/entry";
    }

    /** Các hãng dùng chung giao diện, chỉ khác dữ liệu theo maCode */
    @GetMapping("/shipping/{maCode}")
    public String shippingPage(@PathVariable String maCode, Model model, HttpServletResponse response) {
        Optional<ShippingCarrier> found = donViResolver.find(maCode);
        if (found.isEmpty()) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            model.addAttribute("message", "Không tìm thấy đơn vị vận chuyển với mã này.");
            return "shipping/not-found";
        }

        ShippingCarrier dvvc = found.get();
        if (!ShippingCarrierResolver.isActive(dvvc)) {
            model.addAttribute("message", "Đơn vị vận chuyển \"" + dvvc.getTenDonVi() + "\" đang ngừng hoạt động.");
            return "shipping/not-found";
        }

        model.addAttribute("maCode", dvvc.getMaCode());
        model.addAttribute("tenDonVi", dvvc.getTenDonVi());
        return "shipping/dashboard";
    }

    /** Trang quản lý đối tác, quyền kiểm ở API */
    @GetMapping("/management/shipping-carriers")
    public String carrierManagementPage() {
        return "shipping/carriers";
    }
}
