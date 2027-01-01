package com.bookloop.filter.auth;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.bookloop.constant.auth.AccountStatus;
import com.bookloop.constant.auth.Role;
import com.bookloop.entity.identity.Account;
import com.bookloop.repository.identity.AccountRepository;
import com.bookloop.service.auth.JwtService;
import com.bookloop.service.auth.RevokedTokenService;
import com.bookloop.service.auth.AccountTokenService;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final RevokedTokenService revokedTokenService;
    private final AccountTokenService accountTokenService;
    private final AccountRepository accountRepository;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String authorizationHeader =
                request.getHeader("Authorization");

        if (authorizationHeader == null
                || !authorizationHeader.startsWith("Bearer ")) {

            filterChain.doFilter(request, response);
            return;
        }

        String token = authorizationHeader.substring(7);

        try {

            // Chữ ký và hạn dùng
            if (!jwtService.isTokenValid(token)) {
                filterChain.doFilter(request, response);
                return;
            }

            Claims claims = jwtService.extractClaims(token);

            Integer maND = claims.get("maND", Integer.class);
            Integer maTK = claims.get("maTK", Integer.class);

            if (maND == null || maTK == null) {
                filterChain.doFilter(request, response);
                return;
            }

            // Đã đăng xuất chưa
            String jti = claims.getId();

            if (jti == null
                    || revokedTokenService.isRevoked(jti)) {

                SecurityContextHolder.clearContext();
                filterChain.doFilter(request, response);
                return;
            }

            if (claims.getIssuedAt() == null) {
                SecurityContextHolder.clearContext();
                filterChain.doFilter(request, response);
                return;
            }

            Instant issuedAt =
                    claims.getIssuedAt().toInstant();

            // Tài khoản bị khóa sau khi token được cấp thì không dùng được nữa
            if (accountTokenService.isTokenInvalid(
                    maTK,
                    issuedAt
            )) {

                SecurityContextHolder.clearContext();
                filterChain.doFilter(request, response);
                return;
            }

            Account taiKhoan =
                    accountRepository.findById(maTK)
                            .orElse(null);

            if (taiKhoan == null) {
                SecurityContextHolder.clearContext();
                filterChain.doFilter(request, response);
                return;
            }

            // Tài khoản phải đúng của người trong token
            if (taiKhoan.getNguoiDung() == null
                    || !maND.equals(
                    taiKhoan.getNguoiDung().getMaND()
            )) {

                SecurityContextHolder.clearContext();
                filterChain.doFilter(request, response);
                return;
            }

            if (!AccountStatus.HOAT_DONG.name()
                    .equals(taiKhoan.getTrangThai())) {

                SecurityContextHolder.clearContext();
                filterChain.doFilter(request, response);
                return;
            }

            // Vai trò lấy từ database chứ không tin trong JWT,
            // vì có thể vừa bị đổi
            String vaiTroHienTai =
                    taiKhoan.getVaiTro();

            Role role =
                    Role.valueOf(vaiTroHienTai);

            SimpleGrantedAuthority authority =
                    new SimpleGrantedAuthority(
                            role.getAuthority()
                    );

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(
                            maND,
                            null,
                            List.of(authority)
                    );

            authentication.setDetails(
                    new AuthenticatedUserDetails(
                            maND,
                            maTK,
                            vaiTroHienTai
                    )
            );

            SecurityContextHolder
                    .getContext()
                    .setAuthentication(authentication);

        } catch (Exception e) {

            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }

    public record AuthenticatedUserDetails(
            Integer maND,
            Integer maTK,
            String vaiTro
    ) {
    }
}