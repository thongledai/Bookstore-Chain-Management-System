package com.bookloop.dto.identity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import com.bookloop.dto.auth.LoginResponse;

import java.util.List;

@Getter
@Builder
@AllArgsConstructor
public class ProfileResponse {

    private Integer maND;

    private String email;

    private String hoTen;

    private String soDienThoai;

    private String avatarUrl;

    private String tieuSu;

    // Các tài khoản khác của người này, để header hiện nút chuyển vai trò
    private List<LoginResponse.AccountResponse> taiKhoans;
}