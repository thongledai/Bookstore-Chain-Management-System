package com.bookloop.dto.shipping;

import com.bookloop.entity.identity.Account;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/** Tài khoản đăng nhập của một đơn vị vận chuyển. */
public final class CarrierAccountDto {

    private CarrierAccountDto() {
    }

    public record TaoTaiKhoan(
            @NotBlank(message = "Email không được để trống") @Email(message = "Email không hợp lệ")
            @Size(max = 255) String email,
            @NotBlank(message = "Họ tên không được để trống") @Size(max = 255) String hoTen,
            @NotBlank(message = "Mật khẩu không được để trống")
            @Size(min = 8, max = 72, message = "Mật khẩu phải từ 8 đến 72 ký tự") String matKhau
    ) {
    }

    public record TaiKhoan(Integer maTK, String email, String hoTen, String trangThai, LocalDateTime ngayTao) {
        public static TaiKhoan from(Account tk) {
            return new TaiKhoan(tk.getMaTK(), tk.getNguoiDung().getEmail(), tk.getNguoiDung().getHoTen(),
                    tk.getTrangThai(), tk.getNgayTao());
        }
    }
}
