package com.bookloop.service.store;

import java.time.LocalDateTime;
import com.bookloop.repository.store.StoreChangeRequestRepository;
import com.bookloop.entity.catalog.StoreChangeRequest;
import com.bookloop.dto.store.StoreChangeResponse;
import com.bookloop.constant.auth.AccountStatus;
import com.bookloop.constant.auth.Role;
import com.bookloop.constant.catalog.ApprovalStatus;
import com.bookloop.entity.catalog.Store;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.entity.identity.User;
import com.bookloop.entity.location.PhuongXa;
import com.bookloop.service.location.LocationService;
import com.bookloop.entity.identity.Account;
import com.bookloop.repository.identity.UserRepository;
import com.bookloop.repository.identity.AccountRepository;
import com.bookloop.dto.payment.BankAccountRequest;
import com.bookloop.dto.store.CreateStoreRequest;
import com.bookloop.dto.store.StoreResponse;
import com.bookloop.dto.store.StoreRegistrationResponse;
import com.bookloop.dto.store.UpdateStoreRequest;
import com.bookloop.repository.store.StoreRepository;
import com.bookloop.security.store.StoreAccess;
import com.bookloop.service.notification.BusinessNotificationService;
import com.bookloop.repository.system.SystemLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class StoreService {
    private final StoreRepository storeRepository;
    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final StoreAccess storeAccess;
    private final LocationService locationService;
    private final SystemLogRepository systemLogRepository;
    private final BusinessNotificationService businessNotificationService;
    private final StoreChangeRequestRepository storeChangeRequestRepository;

    @Transactional(readOnly = true)
    public StoreResponse getMyStore() {
        Integer maND = storeAccess.requireOwner();
        Store store = storeRepository.findByChuShop_MaND(maND)
                .orElseThrow(() -> new BusinessException("Bạn chưa đăng ký cửa hàng"));
        StoreResponse response = toOwnerResponse(store);
        if (ApprovalStatus.TU_CHOI.name().equals(store.getTrangThaiDuyet())) {
            return systemLogRepository
                    .findFirstByLoaiDoiTuongAndMaDoiTuongAndHanhDongOrderByThoiGianDescMaNhatKyDesc(
                            "CUA_HANG", store.getMaCH(), "TU_CHOI_CUA_HANG")
                    .map(log -> response.withLyDoTuChoi(log.getMoTa()))
                    .orElse(response);
        }
        return response;
    }

    @Transactional
    public StoreResponse create(CreateStoreRequest request) {
        Integer maND = storeAccess.requireOwner();
        return StoreResponse.from(createStore(maND, request));
    }

    /**
     * Khách đăng ký mở cửa hàng: tạo tài khoản Chủ cửa hàng và một cửa hàng chờ duyệt.
     * Vào xem trạng thái được ngay, nhưng duyệt xong mới đăng sách được.
     */
    @Transactional
    public StoreRegistrationResponse registerAsCustomer(CreateStoreRequest request) {
        Integer maND = storeAccess.requireCustomer();
        if (accountRepository.existsByNguoiDung_MaNDAndVaiTro(maND, Role.CHU_CUA_HANG.name())) {
            throw new BusinessException("Bạn đã có tài khoản chủ cửa hàng. Hãy chuyển sang tài khoản đó để quản lý gian hàng.");
        }
        Store store = createStore(maND, request);
        Account taiKhoan = accountRepository.save(Account.builder()
                .nguoiDung(store.getChuShop())
                .vaiTro(Role.CHU_CUA_HANG.name())
                .trangThai(AccountStatus.HOAT_DONG.name())
                .build());
        return new StoreRegistrationResponse(taiKhoan.getMaTK(), StoreResponse.from(store));
    }

    private Store createStore(Integer maND, CreateStoreRequest request) {
        if (storeRepository.findByChuShop_MaND(maND).isPresent()) {
            throw new BusinessException("Bạn đã có cửa hàng");
        }
        PhuongXa xa = locationService.resolve(request.maTinh(), request.maXa());
        User owner = userRepository.findById(maND)
                .orElseThrow(() -> new BusinessException("Người dùng không tồn tại"));
        String tenCuaHang = storeName(request.tenCuaHang());
        ensureNameAvailable(tenCuaHang, null);
        Store store = Store.builder()
                .chuShop(owner)
                .tenCuaHang(tenCuaHang)
                .moTa(optionalText(request.moTa(), "Mô tả", 1000))
                .tinh(xa.getTinh())
                .xa(xa)
                .diaChiChiTiet(requireText(request.diaChiChiTiet(), "Địa chỉ chi tiết", 500))
                .soDienThoaiCH(requireText(request.soDienThoaiCH(), "Số điện thoại cửa hàng", 20))
                .trangThaiDuyet(ApprovalStatus.CHO_DUYET.name())
                .build();
        if (request.maNganHang() != null || request.soTaiKhoan() != null || request.tenChuTaiKhoan() != null) {
            assignBankAccount(store, request.maNganHang(), request.soTaiKhoan(), request.tenChuTaiKhoan());
        }
        Store daLuu;
        try {
            // Ghi luôn để database kiểm tra trùng tên ngay lúc này,
            // hai người lấy cùng một tên thì người sau nhận lỗi rõ ràng chứ không phải lỗi 500
            daLuu = storeRepository.saveAndFlush(store);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException("Tên này vừa có người lấy mất rồi, bạn chọn tên khác nhé.");
        }
        businessNotificationService.storePendingApproval(daLuu, false);
        return daLuu;
    }

    /**
     * Cửa hàng đang bán thì thay đổi nằm chờ duyệt, khách vẫn mua bình thường.
     * Chưa duyệt hoặc bị từ chối thì sửa thẳng rồi gửi lại.
     */
    @Transactional
    public StoreResponse updateMyStore(UpdateStoreRequest request) {
        Integer maND = storeAccess.requireOwner();
        Store store = storeRepository.findByChuShopMaNDForUpdate(maND)
                .orElseThrow(() -> new BusinessException("Bạn chưa đăng ký cửa hàng"));
        if (ApprovalStatus.TAM_KHOA.name().equals(store.getTrangThaiDuyet())) {
            throw new BusinessException("Cửa hàng đang bị tạm khóa, chưa thể sửa thông tin");
        }

        String tenCuaHang = storeName(request.tenCuaHang());
        ensureNameAvailable(tenCuaHang, store.getMaCH());
        String moTa = optionalText(request.moTa(), "Mô tả", 1000);
        PhuongXa xa = locationService.resolve(request.maTinh(), request.maXa());
        String diaChi = requireText(request.diaChiChiTiet(), "Địa chỉ chi tiết", 500);
        String soDienThoai = requireText(request.soDienThoaiCH(), "Số điện thoại cửa hàng", 20);

        if (ApprovalStatus.DA_DUYET.name().equals(store.getTrangThaiDuyet())) {
            StoreChangeRequest thayDoi = storeChangeRequestRepository.findByCuaHang_MaCH(store.getMaCH())
                    .orElseGet(() -> StoreChangeRequest.builder().cuaHang(store).build());
            thayDoi.setTenCuaHang(tenCuaHang);
            thayDoi.setMoTa(moTa);
            thayDoi.setTinh(xa.getTinh());
            thayDoi.setXa(xa);
            thayDoi.setDiaChiChiTiet(diaChi);
            thayDoi.setSoDienThoaiCH(soDienThoai);
            thayDoi.setTrangThai(ApprovalStatus.CHO_DUYET.name());
            thayDoi.setLyDoTuChoi(null);
            thayDoi.setNgayGui(LocalDateTime.now());
            storeChangeRequestRepository.save(thayDoi);
            businessNotificationService.storeChangePending(store);
            return toOwnerResponse(store);
        }

        store.setTenCuaHang(tenCuaHang);
        store.setMoTa(moTa);
        store.setTinh(xa.getTinh());
        store.setXa(xa);
        store.setDiaChiChiTiet(diaChi);
        store.setSoDienThoaiCH(soDienThoai);
        store.setTrangThaiDuyet(ApprovalStatus.CHO_DUYET.name());
        Store daLuu;
        try {
            daLuu = storeRepository.saveAndFlush(store);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException("Tên này vừa có người lấy mất rồi, bạn chọn tên khác nhé.");
        }
        businessNotificationService.storePendingApproval(daLuu, true);
        return StoreResponse.from(daLuu);
    }

    private StoreResponse toOwnerResponse(Store store) {
        return StoreResponse.from(store).withThayDoi(
                storeChangeRequestRepository.findByCuaHang_MaCH(store.getMaCH())
                        .map(StoreChangeResponse::from).orElse(null));
    }

    /** Bỏ khoảng trắng thừa, không thì "Sách  Hay" và "Sách Hay" thành hai cửa hàng */
    private String storeName(String value) {
        String ten = requireText(value, "Tên cửa hàng", 100).replaceAll("\\s+", " ");
        if (ten.length() < 3) {
            throw new BusinessException("Tên cửa hàng phải từ 3 đến 100 ký tự");
        }
        return ten;
    }

    private void ensureNameAvailable(String ten, Integer maCH) {
        String choDuyet = ApprovalStatus.CHO_DUYET.name();
        boolean daDung = maCH == null
                ? storeRepository.existsByTenCuaHangIgnoreCase(ten)
                        || storeChangeRequestRepository.existsByTenCuaHangIgnoreCaseAndTrangThai(ten, choDuyet)
                : storeRepository.existsByTenCuaHangIgnoreCaseAndMaCHNot(ten, maCH)
                        || storeChangeRequestRepository
                                .existsByTenCuaHangIgnoreCaseAndTrangThaiAndCuaHang_MaCHNot(ten, choDuyet, maCH);
        if (daDung) {
            throw new BusinessException("Tên cửa hàng đã được sử dụng");
        }
    }

    /** Đổi tài khoản nhận tiền. Không cần duyệt lại như đổi thông tin cửa hàng. */
    @Transactional
    public StoreResponse updateBankAccount(BankAccountRequest request) {
        Integer maND = storeAccess.requireOwner();
        Store store = storeRepository.findByChuShopMaNDForUpdate(maND)
                .orElseThrow(() -> new BusinessException("Bạn chưa đăng ký cửa hàng"));
        assignBankAccount(store, request.maNganHang(), request.soTaiKhoan(), request.tenChuTaiKhoan());
        return toOwnerResponse(storeRepository.save(store));
    }

    // Thiếu một trong ba là không chuyển khoản được
    private void assignBankAccount(Store store, String maNganHang, String soTaiKhoan, String tenChuTaiKhoan) {
        store.setMaNganHang(requireText(maNganHang, "Ngân hàng", 20));
        store.setSoTaiKhoan(requireText(soTaiKhoan, "Số tài khoản", 50));
        store.setTenChuTaiKhoan(requireText(tenChuTaiKhoan, "Tên chủ tài khoản", 255));
    }

    private String requireText(String value, String field, int maxLength) {
        String normalized = optionalText(value, field, maxLength);
        if (normalized == null) {
            throw new BusinessException(field + " không được để trống");
        }
        return normalized;
    }

    private String optionalText(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new BusinessException(field + " vượt quá " + maxLength + " ký tự");
        }
        return normalized;
    }
}
