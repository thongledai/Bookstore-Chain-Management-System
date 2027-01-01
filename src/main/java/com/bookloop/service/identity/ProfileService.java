package com.bookloop.service.identity;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bookloop.dto.auth.LoginResponse;
import com.bookloop.dto.identity.ProfileResponse;
import com.bookloop.dto.identity.UpdateProfileRequest;
import com.bookloop.entity.identity.User;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.identity.UserRepository;
import com.bookloop.repository.identity.AccountRepository;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;

    @Transactional
    public ProfileResponse updateProfile(
            Integer maND,
            UpdateProfileRequest request
    ) {

        User nguoiDung = userRepository.findById(maND)
                .orElseThrow(() ->
                        new BusinessException(
                                "Người dùng không tồn tại"
                        )
                );

        String hoTen = request.getHoTen().trim();

        if (hoTen.isEmpty()) {
            throw new BusinessException(
                    "Họ tên không được để trống"
            );
        }

        String soDienThoai = normalizePhone(
                request.getSoDienThoai()
        );

        // Số này có ai khác dùng chưa
        if (soDienThoai != null
                && userRepository.existsBySoDienThoaiAndMaNDNot(
                soDienThoai,
                maND
        )) {

            throw new BusinessException(
                    "Số điện thoại đã được sử dụng"
            );
        }

        nguoiDung.setHoTen(hoTen);
        nguoiDung.setSoDienThoai(soDienThoai);

        String avatarUrl = request.getAvatarUrl();

        if (avatarUrl != null) {
            avatarUrl = avatarUrl.trim();

            if (avatarUrl.isEmpty()) {
                avatarUrl = null;
            }
        }

        nguoiDung.setAvatarUrl(avatarUrl);

        String tieuSu = request.getTieuSu();

        if (tieuSu != null) {
            tieuSu = tieuSu.trim();

            if (tieuSu.isEmpty()) {
                tieuSu = null;
            }
        }

        nguoiDung.setTieuSu(tieuSu);

        userRepository.save(nguoiDung);

        return toProfileResponse(nguoiDung);
    }

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(Integer maND) {

        User nguoiDung = userRepository.findById(maND)
                .orElseThrow(() ->
                        new BusinessException(
                                "Người dùng không tồn tại"
                        )
                );

        return toProfileResponse(nguoiDung);
    }

    private ProfileResponse toProfileResponse(
            User nguoiDung
    ) {
        return ProfileResponse.builder()
                .maND(nguoiDung.getMaND())
                .email(nguoiDung.getEmail())
                .hoTen(nguoiDung.getHoTen())
                .soDienThoai(nguoiDung.getSoDienThoai())
                .avatarUrl(nguoiDung.getAvatarUrl())
                .tieuSu(nguoiDung.getTieuSu())
                .taiKhoans(
                        accountRepository
                                .findByNguoiDung_MaND(nguoiDung.getMaND())
                                .stream()
                                .map(taiKhoan ->
                                        LoginResponse.AccountResponse.builder()
                                                .maTK(taiKhoan.getMaTK())
                                                .vaiTro(taiKhoan.getVaiTro())
                                                .trangThai(taiKhoan.getTrangThai())
                                                .build()
                                )
                                .toList()
                )
                .build();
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
}