package com.bookloop.service.auth;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bookloop.constant.auth.AccountStatus;
import com.bookloop.constant.auth.Role;
import com.bookloop.dto.auth.*;
import com.bookloop.entity.auth.VerificationCode;
import com.bookloop.entity.identity.User;
import com.bookloop.entity.identity.Account;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.auth.VerificationCodeRepository;
import com.bookloop.repository.identity.UserRepository;
import com.bookloop.repository.identity.AccountRepository;
import com.bookloop.service.auth.EmailService;

import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.time.LocalDateTime;
import java.util.concurrent.ThreadLocalRandom;
import java.util.Optional;


@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final VerificationCodeRepository verificationCodeRepository;
    private static final String LOAI_XAC_THUC_DANG_KY = "DANG_KY";
    private final EmailService emailService;
    private static final String LOAI_XAC_THUC_QUEN_MAT_KHAU = "QUEN_MAT_KHAU";
    private static final long OTP_RESEND_COOLDOWN_SECONDS = 60;

    private final RevokedTokenService revokedTokenService;
    private final AccountTokenService accountTokenService;

    @Transactional
    public void register(RegisterRequest request) {

        String email = normalizeEmail(request.getEmail());
        String soDienThoai = normalizePhone(request.getSoDienThoai());

        if (userRepository.existsByEmail(email)) {
            User nguoiDungTonTai = userRepository
                    .findByEmail(email)
                    .orElseThrow(() ->
                            new BusinessException("Không thể tìm thấy người dùng với email này")
                    );

            Optional<Account> taiKhoanKhachHang =
                    accountRepository.findByNguoiDung_MaNDAndVaiTro(
                            nguoiDungTonTai.getMaND(),
                            Role.KHACH_HANG.name()
                    );

            if (taiKhoanKhachHang.isPresent()
                    && AccountStatus.CHO_XAC_THUC.name()
                    .equals(taiKhoanKhachHang.get().getTrangThai())) {
                throw new BusinessException(
                        "Email này đã đăng ký nhưng chưa xác thực. Bạn tiếp tục xác thực tài khoản nhé."
                );
            }

            throw new BusinessException("Email đã được sử dụng");
        }

        if (soDienThoai != null
                && userRepository.existsBySoDienThoai(soDienThoai)) {

            throw new BusinessException(
                    "Số điện thoại đã được sử dụng"
            );
        }

        String matKhauMaHoa =
                passwordEncoder.encode(request.getMatKhau());

        User nguoiDung = User.builder()
                .email(email)
                .matKhau(matKhauMaHoa)
                .hoTen(request.getHoTen().trim())
                .soDienThoai(soDienThoai)
                .build();

        userRepository.save(nguoiDung);

        // Chưa nhập OTP thì chưa cho hoạt động
        Account taiKhoan = Account.builder()
                .nguoiDung(nguoiDung)
                .vaiTro(Role.KHACH_HANG.name())
                .trangThai(AccountStatus.CHO_XAC_THUC.name())
                .build();

        accountRepository.save(taiKhoan);

        String maOtp = String.format(
                "%06d",
                ThreadLocalRandom.current().nextInt(1_000_000)
        );

        // OTP sống 5 phút
        LocalDateTime thoiGianHetHan =
                LocalDateTime.now().plusMinutes(5);

        VerificationCode maXacThuc = VerificationCode.builder()
                .nguoiDung(nguoiDung)
                .maOtp(maOtp)
                .loaiXacThuc(LOAI_XAC_THUC_DANG_KY)
                .thoiGianHetHan(thoiGianHetHan)
                .daSuDung(false)
                .build();

        verificationCodeRepository.save(maXacThuc);
        emailService.sendRegisterOtpEmail(email, maOtp);
    }

    @Transactional
    public void resetPassword(
            ResetPasswordRequest request
    ) {

        String email =
                normalizeEmail(
                        request.getEmail()
                );


        User nguoiDung =
                userRepository
                        .findByEmail(email)
                        .orElseThrow(() ->
                                new BusinessException(
                                        "Email không tồn tại"
                                )
                        );


        if (!request.getMatKhauMoi()
                .equals(
                        request.getXacNhanMatKhauMoi()
                )) {

            throw new BusinessException(
                    "Xác nhận mật khẩu mới không khớp"
            );
        }


        VerificationCode maXacThuc =
                verificationCodeRepository
                        .findTopByNguoiDung_MaNDAndLoaiXacThucAndDaSuDungFalseOrderByNgayTaoDesc(
                                nguoiDung.getMaND(),
                                LOAI_XAC_THUC_QUEN_MAT_KHAU
                        )
                        .orElseThrow(() ->
                                new BusinessException(
                                        "Không tìm thấy mã OTP đặt lại mật khẩu"
                                )
                        );


        if (LocalDateTime.now()
                .isAfter(
                        maXacThuc.getThoiGianHetHan()
                )) {

            throw new BusinessException(
                    "Mã OTP đã hết hạn"
            );
        }


        if (!maXacThuc.getMaOtp()
                .equals(
                        request.getMaOtp()
                )) {

            throw new BusinessException(
                    "Mã OTP không chính xác"
            );
        }


        String matKhauMoiMaHoa =
                passwordEncoder.encode(
                        request.getMatKhauMoi()
                );


        nguoiDung.setMatKhau(
                matKhauMoiMaHoa
        );


        maXacThuc.setDaSuDung(true);


        userRepository.save(
                nguoiDung
        );

        verificationCodeRepository.save(
                maXacThuc
        );


        /* Đổi mật khẩu rồi thì đăng xuất hết chỗ khác */
        accountRepository
                .findByNguoiDung_MaND(
                        nguoiDung.getMaND()
                )
                .forEach(taiKhoan ->
                        accountTokenService
                                .invalidateAllTokens(
                                        taiKhoan.getMaTK()
                                )
                );
    }

    @Transactional
    public void resendForgotPasswordOtp(
            ResendForgotPasswordOtpRequest request
    ) {

        String email =
                normalizeEmail(
                        request.getEmail()
                );

        User nguoiDung =
                userRepository
                        .findByEmail(email)
                        .orElseThrow(() ->
                                new BusinessException(
                                        "Email không tồn tại"
                                )
                        );


        sendForgotPasswordOtp(
                nguoiDung,
                email
        );
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {

        String email = normalizeEmail(request.getEmail());

        User nguoiDung = userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new BusinessException("Email không tồn tại")
                );

        sendForgotPasswordOtp(
                nguoiDung,
                email
        );
    }
    private void sendForgotPasswordOtp(
            User nguoiDung,
            String email
    ) {

        Optional<VerificationCode> otpHienTai =
                verificationCodeRepository
                        .findTopByNguoiDung_MaNDAndLoaiXacThucAndDaSuDungFalseOrderByNgayTaoDesc(
                                nguoiDung.getMaND(),
                                LOAI_XAC_THUC_QUEN_MAT_KHAU
                        );

        if (otpHienTai.isPresent()) {

            VerificationCode otp =
                    otpHienTai.get();

            LocalDateTime now =
                    LocalDateTime.now();

            if (otp.getNgayTao() != null
                    && now.isBefore(
                    otp.getNgayTao()
                            .plusSeconds(
                                    OTP_RESEND_COOLDOWN_SECONDS
                            )
            )) {

                throw new BusinessException(
                        "Bạn đợi 60 giây rồi hãy gửi lại OTP"
                );
            }

            otp.setDaSuDung(true);

            verificationCodeRepository.save(otp);
        }


        String maOtp =
                String.format(
                        "%06d",
                        ThreadLocalRandom
                                .current()
                                .nextInt(1_000_000)
                );

        LocalDateTime thoiGianHetHan =
                LocalDateTime
                        .now()
                        .plusMinutes(5);


        VerificationCode maXacThuc =
                VerificationCode.builder()
                        .nguoiDung(nguoiDung)
                        .maOtp(maOtp)
                        .loaiXacThuc(
                                LOAI_XAC_THUC_QUEN_MAT_KHAU
                        )
                        .thoiGianHetHan(
                                thoiGianHetHan
                        )
                        .daSuDung(false)
                        .build();


        verificationCodeRepository.save(
                maXacThuc
        );

        emailService.sendForgotPasswordOtpEmail(
                email,
                maOtp
        );
    }

    @Transactional
    public void resendRegisterOtp(ResendRegisterOtpRequest request) {

        String email = normalizeEmail(request.getEmail());

        User nguoiDung = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new BusinessException("Email không tồn tại"));

        Account taiKhoan = accountRepository
                .findByNguoiDung_MaNDAndVaiTro(
                        nguoiDung.getMaND(),
                        Role.KHACH_HANG.name()
                )
                .orElseThrow(() ->
                        new BusinessException("Không tìm thấy tài khoản khách hàng"));

        // Xác thực rồi thì khỏi gửi lại
        if (AccountStatus.HOAT_DONG.name()
                .equals(taiKhoan.getTrangThai())) {

            throw new BusinessException(
                    "Tài khoản đã được xác thực, không cần gửi lại OTP"
            );
        }

        if (!AccountStatus.CHO_XAC_THUC.name()
                .equals(taiKhoan.getTrangThai())) {

            throw new BusinessException(
                    "Tài khoản không ở trạng thái chờ xác thực"
            );
        }

        Optional<VerificationCode> otpHienTai =
                verificationCodeRepository
                        .findTopByNguoiDung_MaNDAndLoaiXacThucAndDaSuDungFalseOrderByNgayTaoDesc(
                                nguoiDung.getMaND(),
                                LOAI_XAC_THUC_DANG_KY
                        );

        // Đợi 60 giây là gửi lại được, không cần chờ mã cũ hết hạn
        if (otpHienTai.isPresent()) {

            LocalDateTime now = LocalDateTime.now();
            LocalDateTime ngayCoTheGuiLai =
                    otpHienTai.get().getNgayTao().plusSeconds(60);

            if (now.isBefore(ngayCoTheGuiLai)) {
                long conLai =
                        java.time.Duration.between(now, ngayCoTheGuiLai)
                                .getSeconds() + 1;

                throw new BusinessException(
                        "Bạn đợi " + conLai + " giây trước khi gửi lại OTP"
                );
            }

            // Gửi mã mới thì mã cũ bỏ
            otpHienTai.get().setDaSuDung(true);
            verificationCodeRepository.save(otpHienTai.get());
        }

        String maOtpMoi = String.format(
                "%06d",
                ThreadLocalRandom.current().nextInt(1_000_000)
        );

        LocalDateTime thoiGianHetHan =
                LocalDateTime.now().plusMinutes(5);

        VerificationCode maXacThucMoi = VerificationCode.builder()
                .nguoiDung(nguoiDung)
                .maOtp(maOtpMoi)
                .loaiXacThuc(LOAI_XAC_THUC_DANG_KY)
                .thoiGianHetHan(thoiGianHetHan)
                .daSuDung(false)
                .build();

        verificationCodeRepository.save(maXacThucMoi);

        emailService.sendRegisterOtpEmail(
                email,
                maOtpMoi
        );
    }

    @Transactional
    public void verifyRegisterOtp(
            VerifyRegisterOtpRequest request
    ) {

        String email = normalizeEmail(request.getEmail());

        User nguoiDung = userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new BusinessException(
                                "Email không tồn tại"
                        )
                );

        Account taiKhoan = accountRepository
                .findByNguoiDung_MaNDAndVaiTro(
                        nguoiDung.getMaND(),
                        Role.KHACH_HANG.name()
                )
                .orElseThrow(() ->
                        new BusinessException(
                                "Tài khoản không tồn tại"
                        )
                );

        if (AccountStatus.HOAT_DONG.name()
                .equals(taiKhoan.getTrangThai())) {

            throw new BusinessException(
                    "Tài khoản đã được xác thực"
            );
        }

        if (!AccountStatus.CHO_XAC_THUC.name()
                .equals(taiKhoan.getTrangThai())) {

            throw new BusinessException(
                    "Tài khoản không ở trạng thái chờ xác thực"
            );
        }

        VerificationCode maXacThuc = verificationCodeRepository
                .findTopByNguoiDung_MaNDAndLoaiXacThucAndDaSuDungFalseOrderByNgayTaoDesc(
                        nguoiDung.getMaND(),
                        LOAI_XAC_THUC_DANG_KY
                )
                .orElseThrow(() ->
                        new BusinessException(
                                "Không tìm thấy mã OTP"
                        )
                );

        if (LocalDateTime.now()
                .isAfter(maXacThuc.getThoiGianHetHan())) {

            throw new BusinessException(
                    "Mã OTP đã hết hạn"
            );
        }

        if (!maXacThuc.getMaOtp()
                .equals(request.getMaOtp())) {

            throw new BusinessException(
                    "Mã OTP không chính xác"
            );
        }

        taiKhoan.setTrangThai(
                AccountStatus.HOAT_DONG.name()
        );

        maXacThuc.setDaSuDung(true);

        accountRepository.save(taiKhoan);
        verificationCodeRepository.save(maXacThuc);
    }
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {

        String email = normalizeEmail(request.getEmail());

        User nguoiDung = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new BusinessException(
                                "Email hoặc mật khẩu không chính xác"
                        )
                );

        boolean matKhauDung = passwordEncoder.matches(
                request.getMatKhau(),
                nguoiDung.getMatKhau()
        );

        if (!matKhauDung) {
            throw new BusinessException(
                    "Email hoặc mật khẩu không chính xác"
            );
        }

        List<Account> taiKhoans =
                accountRepository
                        .findByNguoiDung_MaNDAndTrangThai(
                                nguoiDung.getMaND(),
                                AccountStatus.HOAT_DONG.name()
                        );

        if (taiKhoans.isEmpty()) {
            boolean dangChoXacThuc = accountRepository
                    .findByNguoiDung_MaNDAndVaiTro(
                            nguoiDung.getMaND(),
                            Role.KHACH_HANG.name()
                    )
                    .map(tk -> AccountStatus.CHO_XAC_THUC.name()
                            .equals(tk.getTrangThai()))
                    .orElse(false);

            if (dangChoXacThuc) {
                throw new BusinessException(
                        "Tài khoản chưa được xác thực. Bạn xác thực email trước khi đăng nhập nhé."
                );
            }

            throw new BusinessException(
                    "Người dùng không có tài khoản đang hoạt động"
            );
        }

        // Chỉ có một vai trò thì vào thẳng
        if (taiKhoans.size() == 1) {

            Account taiKhoan = taiKhoans.get(0);

            String token = jwtService.generateToken(
                    nguoiDung.getMaND(),
                    taiKhoan.getMaTK(),
                    taiKhoan.getVaiTro()
            );

            return LoginResponse.builder()
                    .maND(nguoiDung.getMaND())
                    .maTK(taiKhoan.getMaTK())
                    .vaiTro(taiKhoan.getVaiTro())
                    .token(token)
                    .roleSelectionToken(null)
                    .canChonVaiTro(false)
                    .taiKhoans(toAccountResponse(taiKhoans))
                    .build();
        }

        // Nhiều vai trò thì cho chọn
        String roleSelectionToken =
                jwtService.generateRoleSelectionToken(
                        nguoiDung.getMaND()
                );

        return LoginResponse.builder()
                .maND(nguoiDung.getMaND())
                .maTK(null)
                .vaiTro(null)
                .token(null)
                .roleSelectionToken(roleSelectionToken)
                .canChonVaiTro(true)
                .taiKhoans(toAccountResponse(taiKhoans))
                .build();
    }

    @Transactional
    public void logout(String token) {

        if (!jwtService.isTokenValid(token)) {
            throw new BusinessException(
                    "Token không hợp lệ hoặc đã hết hạn"
            );
        }

        String jti = jwtService.extractJti(token);

        if (jti == null) {
            throw new BusinessException(
                    "JWT không có mã định danh"
            );
        }

        Date expiration = jwtService.extractExpiration(token);

        revokedTokenService.revokeToken(
                jti,
                expiration.toInstant()
        );
    }

    @Transactional
    public void changePassword(
            Integer maND,
            ChangePasswordRequest request
    ) {

        User nguoiDung = userRepository.findById(maND)
                .orElseThrow(() ->
                        new BusinessException("Người dùng không tồn tại")
                );

        boolean matKhauDung = passwordEncoder.matches(
                request.getMatKhauHienTai(),
                nguoiDung.getMatKhau()
        );

        if (!matKhauDung) {
            throw new BusinessException(
                    "Mật khẩu hiện tại không chính xác"
            );
        }

        if (!request.getMatKhauMoi()
                .equals(request.getXacNhanMatKhauMoi())) {

            throw new BusinessException(
                    "Xác nhận mật khẩu mới không khớp"
            );
        }

        String matKhauMoiMaHoa = passwordEncoder.encode(
                request.getMatKhauMoi()
        );

        nguoiDung.setMatKhau(matKhauMoiMaHoa);

        userRepository.save(nguoiDung);
    }

    private List<LoginResponse.AccountResponse> toAccountResponse(
            List<Account> taiKhoans
    ) {
        return taiKhoans.stream()
                .map(taiKhoan ->
                        LoginResponse.AccountResponse.builder()
                                .maTK(taiKhoan.getMaTK())
                                .vaiTro(taiKhoan.getVaiTro())
                                .trangThai(taiKhoan.getTrangThai())
                                .build()
                )
                .toList();
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizePhone(String soDienThoai) {

        if (soDienThoai == null) {
            return null;
        }

        String phone = soDienThoai.trim();

        if (phone.isEmpty()) {
            return null;
        }

        return phone;
    }

    @Transactional(readOnly = true)
    public LoginResponse selectRole(
            String roleSelectionToken,
            Integer maTK
    ) {

        if (!jwtService.isTokenValid(roleSelectionToken)) {
            throw new BusinessException(
                    "Phiên chọn vai trò đã hết hạn"
            );
        }

        // Phải đúng loại token chọn vai trò
        if (!jwtService.isRoleSelectionToken(roleSelectionToken)) {
            throw new BusinessException(
                    "Token không hợp lệ"
            );
        }

        Integer maND = jwtService.extractUserId(
                roleSelectionToken
        );

        return loginToAccount(maND, maTK);
    }

    /**
     * Chuyển qua lại giữa các vai trò của mình (ví dụ Khách hàng sang Chủ cửa hàng) mà khỏi nhập lại mật khẩu,
     * vì mật khẩu là của người, không phải của từng tài khoản.
     */
    @Transactional
    public LoginResponse switchAccount(
            Integer maND,
            Integer maTKDich,
            String tokenHienTai
    ) {

        if (maTKDich.equals(jwtService.extractAccountId(tokenHienTai))) {
            throw new BusinessException(
                    "Bạn đang dùng tài khoản này"
            );
        }

        LoginResponse response = loginToAccount(maND, maTKDich);

        // Token cũ thì hủy như lúc đăng xuất
        String jti = jwtService.extractJti(tokenHienTai);

        if (jti != null) {
            revokedTokenService.revokeToken(
                    jti,
                    jwtService.extractExpiration(tokenHienTai).toInstant()
            );
        }

        return response;
    }

    // Lúc đăng nhập và lúc chuyển vai trò đều qua đây.
    // Tài khoản phải của đúng người đó và đang hoạt động.
    private LoginResponse loginToAccount(
            Integer maND,
            Integer maTK
    ) {

        Account taiKhoan = accountRepository.findById(maTK)
                .orElseThrow(() ->
                        new BusinessException(
                                "Tài khoản không tồn tại"
                        )
                );

        if (!taiKhoan.getNguoiDung()
                .getMaND()
                .equals(maND)) {

            throw new BusinessException(
                    "Tài khoản không thuộc người dùng này"
            );
        }

        if (!AccountStatus.HOAT_DONG.name().equals(
                taiKhoan.getTrangThai()
        )) {

            throw new BusinessException(
                    "Tài khoản đang bị khóa hoặc không hoạt động"
            );
        }

        String token = jwtService.generateToken(
                maND,
                taiKhoan.getMaTK(),
                taiKhoan.getVaiTro()
        );

        return LoginResponse.builder()
                .maND(maND)
                .maTK(taiKhoan.getMaTK())
                .vaiTro(taiKhoan.getVaiTro())
                .token(token)
                .roleSelectionToken(null)
                .canChonVaiTro(false)
                .taiKhoans(
                        toAccountResponse(
                                List.of(taiKhoan)
                        )
                )
                .build();
    }
}