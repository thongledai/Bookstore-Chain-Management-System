package com.bookloop.service.shipping;

import com.bookloop.constant.shipping.CarrierStatus;
import com.bookloop.entity.shipping.ShippingCarrier;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.shipping.ShippingCarrierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/** Từ maCode trên URL ra hãng. Ai được dùng mã nào thì CarrierAccess kiểm. */
@Component
@RequiredArgsConstructor
public class ShippingCarrierResolver {

    /** Chỉ cho chữ, số, gạch ngang, gạch dưới */
    public static final Pattern CODE_PATTERN = Pattern.compile("^[A-Z0-9_-]{2,30}$");

    private final ShippingCarrierRepository donViRepository;

    /** Đổi sang viết hoa, sai dạng thì trả null. /shipping/ghn và /shipping/GHN là một. */
    public static String normalize(String maCode) {
        if (maCode == null) {
            return null;
        }
        String code = maCode.trim().toUpperCase(Locale.ROOT);
        return CODE_PATTERN.matcher(code).matches() ? code : null;
    }

    public Optional<ShippingCarrier> find(String maCode) {
        String code = normalize(maCode);
        return code == null ? Optional.empty() : donViRepository.findByMaCode(code);
    }

    public ShippingCarrier require(String maCode) {
        return find(maCode).orElseThrow(() -> new BusinessException("Đơn vị vận chuyển không tồn tại"));
    }

    /** Hãng đã ngừng thì không nhận hay cập nhật đơn nữa */
    public ShippingCarrier requireActive(String maCode) {
        ShippingCarrier dvvc = require(maCode);
        if (!isActive(dvvc)) {
            throw new BusinessException("Đơn vị vận chuyển đang ngừng hoạt động");
        }
        return dvvc;
    }

    public static boolean isActive(ShippingCarrier dvvc) {
        return CarrierStatus.HOAT_DONG.name().equalsIgnoreCase(dvvc.getTrangThai());
    }
}
