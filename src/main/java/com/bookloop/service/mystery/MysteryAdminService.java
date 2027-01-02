package com.bookloop.service.mystery;

import com.bookloop.constant.order.OrderStatus;
import com.bookloop.constant.order.ReturnStatus;
import com.bookloop.dto.mystery.MysteryAdminResponse;
import com.bookloop.dto.mystery.SaveMysteryConfigRequest;
import com.bookloop.entity.mystery.MysteryBag;
import com.bookloop.entity.mystery.MysteryConfig;
import com.bookloop.entity.mystery.MysteryShop;
import com.bookloop.entity.order.ReturnRequest;
import com.bookloop.entity.order.StoreOrder;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.mystery.MysteryBagRepository;
import com.bookloop.repository.mystery.MysteryConfigRepository;
import com.bookloop.repository.mystery.MysteryShopRepository;
import com.bookloop.repository.order.OrderItemRepository;
import com.bookloop.repository.order.ReturnRequestRepository;
import com.bookloop.repository.store.StoreRepository;
import com.bookloop.service.membership.MembershipNotifier;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MysteryAdminService {

    private static final int SO_DON_HIEN = 200;
    private static final List<String> DANG_XU_LY = List.of(
            OrderStatus.CHO_XU_LY.name(), OrderStatus.DA_XAC_NHAN.name(), OrderStatus.DANG_LAY_HANG.name(),
            OrderStatus.DA_LAY_HANG.name(), OrderStatus.DANG_GIAO.name());
    private static final List<String> KHIEU_NAI_MO = List.of(
            ReturnStatus.CHO_CUA_HANG.name(), ReturnStatus.CUA_HANG_TU_CHOI.name(),
            ReturnStatus.KHIEU_NAI.name(), ReturnStatus.CHAP_NHAN.name());

    private final MysteryConfigService configService;
    private final MysteryConfigRepository configRepository;
    private final MysteryShopRepository shopRepository;
    private final MysteryBagRepository bagRepository;
    private final OrderItemRepository orderItemRepository;
    private final ReturnRequestRepository returnRequestRepository;
    private final StoreRepository storeRepository;
    private final MembershipNotifier notifier;
    private final EntityManager entityManager;

    @Transactional(readOnly = true)
    public MysteryAdminResponse overview() {
        MysteryConfig config = configService.get();
        List<MysteryBag> bags = bagRepository.findLatest(PageRequest.of(0, SO_DON_HIEN));
        List<Integer> ids = bags.stream().map(b -> b.getDonHangCuaHang().getMaDHCH()).toList();
        Map<Integer, ReturnRequest> khieuNai = ids.isEmpty() ? Map.of()
                : returnRequestRepository.findAllByDonHangCuaHang_MaDHCHIn(ids).stream()
                        .collect(Collectors.toMap(r -> r.getDonHangCuaHang().getMaDHCH(), Function.identity()));
        String daGiao = OrderStatus.DA_GIAO.name();
        return new MysteryAdminResponse(
                config.isDangBat(), config.getGiaTui(), config.getGiaTriToiThieu(), config.getGiaTriToiDa(),
                bagRepository.countByStatus(DANG_XU_LY), bagRepository.countByStatus(List.of(daGiao)),
                bagRepository.sumPrice(daGiao), bagRepository.sumCommission(daGiao),
                bagRepository.countIssues(KHIEU_NAI_MO),
                shops(config),
                bags.stream().map(b -> order(b, khieuNai.get(b.getDonHangCuaHang().getMaDHCH()))).toList());
    }

    @Transactional
    public void saveConfig(SaveMysteryConfigRequest request) {
        if (request.giaTriToiThieu().compareTo(request.giaTriToiDa()) > 0) {
            throw new BusinessException("Giá trị tối thiểu không được lớn hơn giá trị tối đa");
        }
        if (request.giaTriToiThieu().compareTo(request.giaTui()) < 0) {
            throw new BusinessException("Giá trị tối thiểu phải từ giá túi trở lên để khách không lỗ");
        }
        MysteryConfig config = configService.get();
        boolean doiDieuKien = config.getGiaTui().compareTo(request.giaTui()) != 0
                || config.getGiaTriToiThieu().compareTo(request.giaTriToiThieu()) != 0
                || config.getGiaTriToiDa().compareTo(request.giaTriToiDa()) != 0;
        config.setDangBat(request.dangBat());
        config.setGiaTui(request.giaTui());
        config.setGiaTriToiThieu(request.giaTriToiThieu());
        config.setGiaTriToiDa(request.giaTriToiDa());
        configRepository.save(config);
        if (doiDieuKien) {
            shopRepository.findAll().stream()
                    .filter(MysteryShop::isDangThamGia)
                    .forEach(s -> storeRepository.findById(s.getMaCH())
                            .ifPresent(ch -> notifier.toShopOwner(ch.getChuShop().getMaND(), "TUI_MU_DOI_DIEU_KIEN",
                                    "Điều kiện túi mù đã thay đổi",
                                    "Sách của bạn tạm ngừng vào túi mù. Xem giá mới và đồng ý lại để tiếp tục tham gia.",
                                    "/store/mystery")));
        }
    }

    private List<MysteryAdminResponse.Shop> shops(MysteryConfig config) {
        Map<Integer, MysteryShop> dongY = shopRepository.findAll().stream()
                .collect(Collectors.toMap(MysteryShop::getMaCH, Function.identity()));
        return entityManager.createQuery("""
                        select c.maCH, c.tenCuaHang, coalesce(sum(m.soLuong), 0)
                        from MysteryShop p join Store c on c.maCH = p.maCH
                        left join Book s on s.cuaHang.maCH = c.maCH left join MysteryBook m on m.maSach = s.maSach
                        group by c.maCH, c.tenCuaHang order by c.tenCuaHang
                        """, Object[].class)
                .getResultList().stream()
                .map(r -> new MysteryAdminResponse.Shop((String) r[1], dongY.get((Integer) r[0]).agreesWith(config),
                        dongY.get((Integer) r[0]).isDangThamGia(), ((Number) r[2]).longValue()))
                .toList();
    }

    private MysteryAdminResponse.Bag order(MysteryBag bag, ReturnRequest khieuNai) {
        StoreOrder order = bag.getDonHangCuaHang();
        OrderStatus trangThai = OrderStatus.fromName(order.getTrangThaiDonHang());
        return new MysteryAdminResponse.Bag(
                order.getMaDHCH(), bag.getNgayTao(), order.getDonHang().getNguoiMua().getHoTen(),
                order.getCuaHang().getTenCuaHang(), bag.getTheLoai(), bag.getGiaTui(), bag.getTongGiaTri(),
                order.getTrangThaiDonHang(), trangThai == null ? order.getTrangThaiDonHang() : trangThai.getDisplayName(),
                bag.getNgayMo() != null,
                orderItemRepository.findAllByDonHangCuaHang_MaDHCHOrderByMaCTDHAsc(order.getMaDHCH()).stream()
                        .map(i -> i.getSach().getTenSach())
                        .toList(),
                khieuNai == null ? null : ReturnStatus.valueOf(khieuNai.getTrangThai()).getDisplayName(),
                khieuNai == null ? null : khieuNai.getLyDo(),
                khieuNai != null && ReturnStatus.KHIEU_NAI.name().equals(khieuNai.getTrangThai()));
    }
}
