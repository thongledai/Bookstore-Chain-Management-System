package com.bookloop.dto.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
@AllArgsConstructor
public class LoginResponse {

    private Integer maND;

    private Integer maTK;

    private String vaiTro;

    // JWT dùng chính thức
    private String token;

    // JWT tạm, chỉ để chọn vai trò
    private String roleSelectionToken;

    private boolean canChonVaiTro;

    private List<AccountResponse> taiKhoans;

    @Getter
    @Builder
    @AllArgsConstructor
    public static class AccountResponse {

        private Integer maTK;

        private String vaiTro;

        private String trangThai;
    }
}