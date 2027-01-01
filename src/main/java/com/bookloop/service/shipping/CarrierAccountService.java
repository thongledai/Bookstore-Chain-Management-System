package com.bookloop.service.shipping;

import com.bookloop.constant.auth.AccountStatus;
import com.bookloop.constant.auth.Role;
import com.bookloop.dto.shipping.CarrierAccountDto.TaiKhoan;
import com.bookloop.dto.shipping.CarrierAccountDto.TaoTaiKhoan;
import com.bookloop.entity.identity.Account;
import com.bookloop.entity.identity.User;
import com.bookloop.entity.shipping.ShippingCarrier;
import com.bookloop.entity.system.SystemLog;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.identity.AccountRepository;
import com.bookloop.repository.identity.UserRepository;
import com.bookloop.repository.system.SystemLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/** Quản lý cấp tài khoản đăng nhập cho đơn vị vận chuyển. Khóa / mở khóa tài khoản vẫn do Quản trị viên làm. */
@Service
@RequiredArgsConstructor
public class CarrierAccountService {

    private final ShippingCarrierResolver carrierResolver;
    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final SystemLogRepository systemLogRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<TaiKhoan> list(String maCode) {
        ShippingCarrier carrier = carrierResolver.require(maCode);
        return accountRepository.findAllByDonViVanChuyen_MaDVVCOrderByMaTKAsc(carrier.getMaDVVC()).stream()
                .map(TaiKhoan::from)
                .toList();
    }

    /** Chỉ nhận email mới: không gắn vai trò vận chuyển vào tài khoản có sẵn của người khác. */
    @Transactional
    public TaiKhoan create(String maCode, TaoTaiKhoan request, Integer maTKQuanLy) {
        ShippingCarrier carrier = carrierResolver.require(maCode);
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException("Email đã được sử dụng");
        }

        User nguoiDung = userRepository.save(User.builder()
                .email(email)
                .matKhau(passwordEncoder.encode(request.matKhau()))
                .hoTen(request.hoTen().trim())
                .build());
        Account taiKhoan = accountRepository.save(Account.builder()
                .nguoiDung(nguoiDung)
                .vaiTro(Role.DON_VI_VAN_CHUYEN.name())
                .trangThai(AccountStatus.HOAT_DONG.name())
                .donViVanChuyen(carrier)
                .build());

        systemLogRepository.save(SystemLog.builder()
                .taiKhoan(accountRepository.getReferenceById(maTKQuanLy))
                .hanhDong("TAO_TAI_KHOAN")
                .loaiDoiTuong("TAI_KHOAN")
                .maDoiTuong(taiKhoan.getMaTK())
                .moTa("Cấp tài khoản cho đơn vị vận chuyển " + carrier.getMaCode())
                .thoiGian(LocalDateTime.now())
                .build());
        return TaiKhoan.from(taiKhoan);
    }
}
