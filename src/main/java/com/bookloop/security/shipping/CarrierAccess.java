package com.bookloop.security.shipping;

import com.bookloop.filter.auth.JwtAuthenticationFilter.AuthenticatedUserDetails;
import com.bookloop.repository.identity.AccountRepository;
import com.bookloop.service.shipping.ShippingCarrierResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Tài khoản đơn vị vận chuyển chỉ được thao tác trên vận đơn của đúng hãng mình.
 * Vai trò đã được SecurityConfig kiểm; ở đây kiểm mã hãng trên URL khớp với hãng gắn vào tài khoản.
 */
@Component
@RequiredArgsConstructor
public class CarrierAccess {

    private final AccountRepository accountRepository;

    public String myCarrierCode() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getDetails() instanceof AuthenticatedUserDetails user)) {
            throw new AccessDeniedException("Vui lòng đăng nhập bằng tài khoản đơn vị vận chuyển");
        }
        return accountRepository.findMaCodeVanChuyen(user.maTK())
                .orElseThrow(() -> new AccessDeniedException("Tài khoản chưa được gắn với đơn vị vận chuyển nào"));
    }

    public void requireCarrier(String maCode) {
        String yeuCau = ShippingCarrierResolver.normalize(maCode);
        if (yeuCau == null || !yeuCau.equalsIgnoreCase(myCarrierCode())) {
            throw new AccessDeniedException("Bạn không có quyền thao tác trên đơn của đơn vị vận chuyển này");
        }
    }
}
