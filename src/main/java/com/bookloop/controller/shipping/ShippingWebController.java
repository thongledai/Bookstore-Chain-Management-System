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

    /** Trang vào của tài khoản vận chuyển: trang tự hỏi API tài khoản thuộc hãng nào rồi chuyển tới /shipping/{maCode}. */
    @GetMapping("/shipping")
    public String shippingEntry() {
        return "shipping/entry";
    }

    /** Trang của từng hãng: cùng giao diện, dữ liệu lọc theo maCode. Dữ liệu chỉ tải được khi đăng nhập đúng tài khoản của hãng. */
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

    /** Trang quản lý đối tác vận chuyển; quyền được kiểm ở API (/api/management/**) và JS. */
    @GetMapping("/management/shipping-carriers")
    public String carrierManagementPage() {
        return "shipping/carriers";
    }
}
