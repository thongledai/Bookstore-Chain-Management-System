package com.bookloop.service.membership;

import com.bookloop.constant.membership.BirthdayGift;
import com.bookloop.constant.membership.GiftSource;
import com.bookloop.constant.membership.GiftStatus;
import com.bookloop.constant.order.OrderStatus;
import com.bookloop.entity.identity.Address;
import com.bookloop.entity.membership.GiftMilestone;
import com.bookloop.entity.membership.MemberGift;
import com.bookloop.entity.membership.MemberProfile;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.identity.AddressRepository;
import com.bookloop.repository.identity.UserRepository;
import com.bookloop.repository.membership.GiftMilestoneRepository;
import com.bookloop.repository.membership.MemberGiftRepository;
import com.bookloop.repository.membership.MembershipPeriodRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MemberGiftService {

    private static final List<GiftStatus> CHUA_GUI = List.of(GiftStatus.CHO_DIA_CHI, GiftStatus.CHO_GUI);

    private final MemberGiftRepository giftRepository;
    private final GiftMilestoneRepository milestoneRepository;
    private final MembershipPeriodRepository periodRepository;
    private final MembershipService membershipService;
    private final MemberProfileStore profileStore;
    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final MembershipNotifier notifier;
    private final EntityManager entityManager;

    @Transactional
    public void sync(Integer maND) {
        if (!periodRepository.existsByMaND(maND)) {
            return;
        }
        profileStore.lock(maND);
        boolean hoiVien = membershipService.activeUntil(maND).isPresent();
        long soCuon = periodRepository.countBooks(maND, OrderStatus.DA_GIAO.name());
        Map<Integer, MemberGift> byMoc = giftRepository.findAllByNguoiNhan_MaNDOrderByMaQuaAsc(maND).stream()
                .filter(g -> g.getNguon() == GiftSource.MOC)
                .collect(Collectors.toMap(MemberGift::getMaMoc, Function.identity()));

        for (GiftMilestone moc : milestoneRepository.findAllByOrderBySoCuonAsc()) {
            MemberGift qua = byMoc.get(moc.getMaMoc());
            if (qua == null) {
                if (moc.isDangDung() && hoiVien && soCuon >= moc.getSoCuon()) {
                    reach(MemberGift.builder()
                            .nguoiNhan(userRepository.getReferenceById(maND))
                            .nguon(GiftSource.MOC)
                            .khoa("MOC-" + moc.getMaMoc())
                            .maMoc(moc.getMaMoc())
                            .soCuon(moc.getSoCuon())
                            .build(), moc);
                }
            } else if (soCuon < qua.getSoCuon()) {
                if (qua.getTrangThai().isNotSent()) {
                    revoke(qua);
                }
            } else if (qua.getTrangThai() == GiftStatus.DA_THU_HOI) {
                if (hoiVien) {
                    reach(qua, moc);
                }
            } else if (qua.getTrangThai().isNotSent() && qua.getTenQua() == null) {
                assign(qua, moc);
                giftRepository.save(qua);
            }
        }
    }

    @Transactional
    public void confirmAddress(Integer maND, Integer maQua, Integer maDiaChi) {
        profileStore.lock(maND);
        MemberGift qua = giftRepository.findById(maQua)
                .filter(g -> g.getNguoiNhan().getMaND().equals(maND))
                .orElseThrow(() -> new BusinessException("Quà không tồn tại"));
        if (!qua.getTrangThai().isNotSent()) {
            throw new BusinessException("Quà đã được gửi hoặc không còn hiệu lực");
        }
        boolean lanDau = qua.getTrangThai() == GiftStatus.CHO_DIA_CHI;
        applyAddress(qua, maND, maDiaChi);
        giftRepository.save(qua);
        if (lanDau) {
            notifier.toManagers("HOI_VIEN_GUI_QUA", "Có quà hội viên cần gửi",
                    "Quà mốc " + qua.getSoCuon() + " cuốn đã có địa chỉ nhận.");
        }
    }

    @Transactional
    public void saveBirthday(Integer maND, LocalDate ngaySinh) {
        membershipService.requireActive(maND);
        MemberProfile hoSo = profileStore.lock(maND);
        if (hoSo.getNgaySinh() != null && giftRepository.existsByNguoiNhan_MaNDAndNguon(maND, GiftSource.SINH_NHAT)) {
            throw new BusinessException("Bạn đã nhận quà sinh nhật nên không đổi được ngày sinh");
        }
        hoSo.setNgaySinh(ngaySinh);
    }

    @Transactional
    public void claimBirthday(Integer maND, BirthdayGift loai, Integer maDiaChi) {
        membershipService.requireActive(maND);
        MemberProfile hoSo = profileStore.lock(maND);
        LocalDate homNay = LocalDate.now();
        if (hoSo.getNgaySinh() == null || hoSo.getNgaySinh().getMonthValue() != homNay.getMonthValue()) {
            throw new BusinessException("Quà sinh nhật nhận trong tháng sinh của bạn");
        }
        String khoa = birthdayKey(homNay.getYear());
        if (giftRepository.existsByNguoiNhan_MaNDAndKhoa(maND, khoa)) {
            throw new BusinessException("Bạn đã nhận quà sinh nhật năm nay");
        }
        MemberGift qua = MemberGift.builder()
                .nguoiNhan(userRepository.getReferenceById(maND))
                .nguon(GiftSource.SINH_NHAT)
                .khoa(khoa)
                .tenQua(loai.getNhan())
                .ngayTao(LocalDateTime.now())
                .build();
        applyAddress(qua, maND, maDiaChi);
        giftRepository.save(qua);
        notifier.toManagers("HOI_VIEN_GUI_QUA", "Có quà sinh nhật cần gửi", "Khách chọn: " + loai.getNhan() + ".");
    }

    @Transactional
    public void updateStatus(Integer maQua, GiftStatus moi, String maVanDon) {
        Integer maND = giftRepository.findOwnerId(maQua)
                .orElseThrow(() -> new BusinessException("Quà không tồn tại"));
        profileStore.lock(maND);
        MemberGift qua = giftRepository.findById(maQua).orElseThrow(() -> new BusinessException("Quà không tồn tại"));
        boolean hopLe = (qua.getTrangThai() == GiftStatus.CHO_GUI && moi == GiftStatus.DANG_GUI)
                || (qua.getTrangThai() == GiftStatus.DANG_GUI && moi == GiftStatus.DA_GIAO);
        if (!hopLe) {
            throw new BusinessException("Không chuyển được quà sang trạng thái này. Vui lòng tải lại danh sách");
        }
        if (qua.getTenQua() == null) {
            throw new BusinessException("Mốc này đang hết quà. Chọn quà thay thế và nhập số lượng ở phần mốc quà trước khi gửi");
        }
        qua.setTrangThai(moi);
        boolean sinhNhat = qua.getNguon() == GiftSource.SINH_NHAT;
        if (moi == GiftStatus.DANG_GUI) {
            qua.setNgayGui(LocalDateTime.now());
            qua.setMaVanDon(maVanDon == null || maVanDon.isBlank() ? null : maVanDon.trim());
            notifier.toMember(maND, "HOI_VIEN_QUA", "Quà của bạn đang trên đường",
                    (sinhNhat ? "Quà sinh nhật" : "Quà bí mật mốc " + qua.getSoCuon() + " cuốn") + " đã được gửi đi.",
                    MembershipNotifier.TRANG_HOI_VIEN);
        } else {
            qua.setNgayGiao(LocalDateTime.now());
            notifier.toMember(maND, "HOI_VIEN_QUA", "Bạn đã nhận quà",
                    "Món quà của bạn là: " + qua.getTenQua() + ".", MembershipNotifier.TRANG_HOI_VIEN);
        }
        giftRepository.save(qua);
    }

    @Transactional(readOnly = true)
    public List<Integer> ownersWaitingForGift(Integer maMoc) {
        return giftRepository.findOwnersWaiting(maMoc, CHUA_GUI);
    }

    public static String birthdayKey(int nam) {
        return "SN-" + nam;
    }

    private void reach(MemberGift qua, GiftMilestone moc) {
        qua.setTrangThai(GiftStatus.CHO_DIA_CHI);
        qua.setNgayTao(LocalDateTime.now());
        boolean coQua = assign(qua, moc);
        giftRepository.save(qua);
        notifier.toMember(qua.getNguoiNhan().getMaND(), "HOI_VIEN_QUA", "Bạn vừa mở được một hộp quà bí mật",
                "Bạn đã đạt mốc " + qua.getSoCuon() + " cuốn. Xác nhận địa chỉ để BookLoop gửi quà.",
                MembershipNotifier.TRANG_HOI_VIEN);
        if (!coQua) {
            notifier.toManagers("HOI_VIEN_HET_QUA", "Mốc " + qua.getSoCuon() + " cuốn đã hết quà",
                    "Có khách vừa đạt mốc này nhưng chưa có quà. Hãy chọn quà thay thế.");
        }
    }

    private boolean assign(MemberGift qua, GiftMilestone moc) {
        if (milestoneRepository.takeGift(moc.getMaMoc()) == 0) {
            return false;
        }
        entityManager.refresh(moc);
        qua.setTenQua(moc.getTenQua());
        qua.setMoTa(moc.getMoTa());
        qua.setHinhAnhUrl(moc.getHinhAnhUrl());
        return true;
    }

    private void revoke(MemberGift qua) {
        if (qua.getTenQua() != null) {
            milestoneRepository.returnGift(qua.getMaMoc(), qua.getTenQua());
        }
        qua.setTenQua(null);
        qua.setMoTa(null);
        qua.setHinhAnhUrl(null);
        qua.setTenNguoiNhan(null);
        qua.setSoDienThoai(null);
        qua.setDiaChi(null);
        qua.setTrangThai(GiftStatus.DA_THU_HOI);
        giftRepository.save(qua);
        notifier.toMember(qua.getNguoiNhan().getMaND(), "HOI_VIEN_QUA", "Hộp quà mốc " + qua.getSoCuon() + " cuốn tạm đóng lại",
                "Có đơn đã trả hàng nên bạn chưa đủ số cuốn. Mua đủ lại thì hộp quà sẽ mở tiếp.",
                MembershipNotifier.TRANG_HOI_VIEN);
    }

    private void applyAddress(MemberGift qua, Integer maND, Integer maDiaChi) {
        Address diaChi = addressRepository.findByMaDiaChiAndNguoiDung_MaND(maDiaChi, maND)
                .orElseThrow(() -> new BusinessException("Địa chỉ không tồn tại"));
        qua.setTenNguoiNhan(diaChi.getTenNguoiNhan());
        qua.setSoDienThoai(diaChi.getSoDienThoai());
        qua.setDiaChi(diaChi.getDiaChiChiTiet() + ", " + diaChi.getPhuongXa() + ", " + diaChi.getTinhThanh());
        qua.setTrangThai(GiftStatus.CHO_GUI);
    }
}
