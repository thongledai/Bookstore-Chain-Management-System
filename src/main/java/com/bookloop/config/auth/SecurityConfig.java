package com.bookloop.config.auth;

import com.bookloop.dto.common.ApiResponse;
import com.bookloop.filter.auth.JwtAuthenticationFilter;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http

                .csrf(csrf -> csrf.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                .authorizeHttpRequests(authorize -> authorize

                        // Mấy trang HTML này để mở vì JWT nằm trong trình duyệt, còn API thì vẫn chặn ở dưới
                        .requestMatchers(
                                "/",
                                "/books/**",
                                "/orders",

                                // Trang của hãng vận chuyển: ai cũng mở được, dữ liệu thì phải qua /api/shipping/**
                                "/shipping",
                                "/shipping/**",
                                // Trang quản lý đối tác: dữ liệu lấy qua /api/management/**
                                "/management/**",
                                // Trang quét mã và hoàn tiền: dữ liệu lấy qua /api/payment/**
                                "/payment/**",
                                "/cart",
                                "/wishlist",
                                "/videos",
                                "/lat-thu-sach",
                                "/bingo",
                                "/hoi-vien",
                                "/tui-mu",
                                "/store/mystery",

                                "/admin",
                                "/admin/dashboard",
                                "/admin/users/**",
                                "/admin/accounts",
                                "/admin/audit-logs",
                                "/admin/reports",
                                "/admin/profile",
                                "/store",
                                "/store/books",
                                "/store/register",
                                "/store-moderation",

                                "/profile",
                                "/addresses",

                                "/checkout",
                                "/order-success",

                                "/store/orders",
                                "/store/posts",
                                "/store/vouchers",

                                "/login",
                                "/register",
                                "/forgot-password",
                                "/change-password",
                                "/verify-register",
                                "/error",
                                "/css/**",
                                "/js/**",
                                "/images/**",

                                // WebSocket không gắn được JWT nên dùng vé một lần
                                "/ws/**"
                        ).permitAll()

                        .requestMatchers(
                                "/api/auth/register",
                                "/api/auth/login",
                                "/api/auth/select-role",
                                "/api/auth/verify-register-otp",
                                "/api/auth/resend-register-otp",
                                "/api/auth/forgot-password",
                                "/api/auth/resend-forgot-password-otp",
                                "/api/auth/reset-password"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/books/**",
                                "/api/posts/**",
                                "/api/membership/plans",
                                "/api/mystery/options",
                                "/api/locations/**"
                        ).permitAll()

                        // Casso không có JWT, controller tự kiểm chữ ký
                        .requestMatchers(HttpMethod.POST, "/api/payment/casso/webhook")
                        .permitAll()

                        .requestMatchers("/api/payment/**")
                        .hasRole("KHACH_HANG")

                        .requestMatchers("/api/admin/**")
                        .hasRole("QUAN_TRI_VIEN")

                        // API riêng từng hãng: /api/shipping/{maCode}/...
                        // CarrierAccess kiểm thêm tài khoản có đúng là của hãng đó không
                        .requestMatchers("/api/shipping/**", "/api/shipping-profile")
                        .hasRole("DON_VI_VAN_CHUYEN")

                        .requestMatchers("/api/management/**")
                        .hasAnyRole("QUAN_LY", "QUAN_TRI_VIEN")

                        .requestMatchers("/api/store/moderation/**")
                        .hasAnyRole("QUAN_LY", "QUAN_TRI_VIEN")

                        // Phải đặt trước luật /api/store/** vì lúc đăng ký thì người ta vẫn là khách hàng
                        .requestMatchers(HttpMethod.POST, "/api/store/register")
                        .hasRole("KHACH_HANG")

                        .requestMatchers("/api/store/**")
                        .hasRole("CHU_CUA_HANG")

                        .requestMatchers("/api/wishlist", "/api/wishlist/**")
                        .hasRole("KHACH_HANG")

                        .requestMatchers("/api/recently-viewed", "/api/recently-viewed/**")
                        .hasRole("KHACH_HANG")

                        .requestMatchers("/api/reviews/**")
                        .hasRole("KHACH_HANG")

                        .requestMatchers("/api/bingo", "/api/bingo/**")
                        .hasRole("KHACH_HANG")

                        .requestMatchers("/api/mystery/**")
                        .hasRole("KHACH_HANG")

                        .requestMatchers("/api/membership", "/api/membership/**")
                        .hasRole("KHACH_HANG")

                        .requestMatchers("/api/vouchers/**")
                        .hasRole("KHACH_HANG")

                        .anyRequest().authenticated()
                )

                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) ->
                                writeError(
                                        response,
                                        HttpServletResponse.SC_UNAUTHORIZED,
                                        "Phiên đăng nhập không hợp lệ hoặc đã hết hạn. Bạn đăng nhập lại nhé."
                                )
                        )
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            String message = accessDeniedException.getMessage();

                            if (message == null || message.isBlank()
                                    || "Access Denied".equalsIgnoreCase(message)) {
                                message = "Bạn không có quyền thực hiện thao tác này.";
                            }

                            writeError(response, HttpServletResponse.SC_FORBIDDEN, message);
                        })
                )

                .formLogin(form -> form.disable())

                .httpBasic(basic -> basic.disable())

                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }

    private static void writeError(HttpServletResponse response, int status, String message)
            throws java.io.IOException {

        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);

        OBJECT_MAPPER.writeValue(
                response.getWriter(),
                ApiResponse.<Void>error(status, message)
        );
    }
}