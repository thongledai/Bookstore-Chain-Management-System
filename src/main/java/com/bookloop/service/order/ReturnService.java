package com.bookloop.service.order;

import com.bookloop.entity.mystery.MysteryBag;
import com.bookloop.repository.mystery.MysteryBagRepository;
import com.bookloop.config.order.ReturnPolicy;
import com.bookloop.constant.order.OrderStatus;
import com.bookloop.constant.order.ReturnStatus;
import com.bookloop.dto.order.ReturnRequestDto.ChoQuanLy;
import com.bookloop.dto.order.ReturnRequestDto.TaoYeuCau;
import com.bookloop.dto.order.ReturnRequestDto.TomTat;
import com.bookloop.entity.order.ReturnRequest;
import com.bookloop.entity.order.StoreOrder;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.identity.UserRepository;
import com.bookloop.repository.order.ReturnRequestRepository;
import com.bookloop.repository.order.StoreOrderRepository;
import com.bookloop.service.management.OperationsChangedEvent;
import com.bookloop.service.notification.BusinessNotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Trả hàng sau khi nhận. Mọi thao tác khóa đơn hàng con trước, nên khách, cửa hàng, quản lý và tiến trình nhả tiền
 * không thể cùng lúc xử lý một đơn theo hai hướng khác nhau.
 */
@Service
@RequiredArgsConstructor
public class ReturnService {

    private final StoreOrderRepository storeOrderRepository;
    private final ReturnRequestRepository returnRequestRepository;
    private final UserRepository userRepository;
    private final OrderSettlementService settlementService;
    private final OrderRealtimeService orderRealtimeService;
    private final BusinessNotificationService businessNotificationService;
    private final ReturnPolicy returnPolicy;
    private final MysteryBagRepository mysteryBagRepository;
    private final ApplicationEventPublisher eventPublisher;

    // ---------------- Khách hàng ----------------

    @Transactional
    public TomTat request(Integer maND, Integer maDHCH, TaoYeuCau body) {
        StoreOrder order = lockCustomerOrder(maND, maDHCH);
        if (returnRequestRepository.existsByDonHangCuaHang_MaDHCH(maDHCH)) {
            throw new BusinessException("Bạn đã gửi yêu cầu trả hàng cho đơn này");
        }
        if (!OrderStatus.DA_GIAO.name().equals(order.getTrangThaiDonHang())) {
            throw new BusinessException("Chỉ trả được đơn đã giao thành công");
        }
        if (!returnPolicy.conHanTraHang(order)) {
            throw new BusinessException("Đã quá " + returnPolicy.soNgayTraHang() + " ngày kể từ khi nhận hàng, không thể trả hàng");
        }

        ReturnRequest yc = returnRequestRepository.save(ReturnRequest.builder()
                .donHangCuaHang(order)
                .nguoiDung(userRepository.getReferenceById(maND))
                .lyDo(reasonOf(maDHCH, body))
                .hinhAnhUrls(joinImages(body.hinhAnhUrls()))
                .trangThai(ReturnStatus.CHO_CUA_HANG.name())
                .build());
        businessNotificationService.returnRequested(order, yc.getLyDo());
        orderRealtimeService.notifyChanged(order);
        return toSummary(yc);
    }

    private String reasonOf(Integer maDHCH, TaoYeuCau body) {
        String lyDo = body.lyDo().trim();
        MysteryBag bag = mysteryBagRepository.findByDonHangCuaHang_MaDHCH(maDHCH).orElse(null);
        if (bag == null) {
            return lyDo;
        }
        if (bag.getNgayMo() == null) {
            throw new BusinessException("Hãy mở túi để đối chiếu sách trước khi khiếu nại");
        }
        if (body.loaiLoi() == null) {
            throw new BusinessException("Túi mù chỉ nhận khiếu nại khi sách lỗi, thiếu sách hoặc tổng giá trị dưới mức cam kết");
        }
        String noiDung = body.loaiLoi().getNhan() + ": " + lyDo;
        return noiDung.length() > 1000 ? noiDung.substring(0, 1000) : noiDung;
    }

    @Transactional
    public TomTat escalate(Integer maND, Integer maDHCH, String noiDung) {
        StoreOrder order = lockCustomerOrder(maND, maDHCH);
        ReturnRequest yc = find(maDHCH);
        if (!returnPolicy.duocKhieuNai(yc)) {
            throw new BusinessException("Hiện chưa thể khiếu nại, hoặc đã hết hạn khiếu nại yêu cầu này");
        }
        yc.setNoiDungKhieuNai(noiDung.trim());
        change(yc, ReturnStatus.KHIEU_NAI);
        businessNotificationService.returnEscalated(order);
        notifyAll(order);
        return toSummary(yc);
    }

    // ---------------- Cửa hàng ----------------

    @Transactional
    public void storeAccept(Integer maND, Integer maDHCH) {
        StoreOrder order = lockStoreOrder(maND, maDHCH);
        ReturnRequest yc = find(maDHCH);
        require(yc, "Yêu cầu này đã được xử lý", ReturnStatus.CHO_CUA_HANG);
        change(yc, ReturnStatus.CHAP_NHAN);
        businessNotificationService.returnAccepted(order);
        notifyAll(order);
    }

    @Transactional
    public void storeReject(Integer maND, Integer maDHCH, String lyDo) {
        StoreOrder order = lockStoreOrder(maND, maDHCH);
        ReturnRequest yc = find(maDHCH);
        require(yc, "Yêu cầu này đã được xử lý", ReturnStatus.CHO_CUA_HANG);
        yc.setPhanHoiCuaHang(lyDo.trim());
        change(yc, ReturnStatus.CUA_HANG_TU_CHOI);
        businessNotificationService.returnRejectedByStore(order, lyDo.trim());
        notifyAll(order);
    }

    /** Cửa hàng đã nhận lại sách: hoàn tiền cho khách, hủy khoản chi, cộng lại tồn kho. */
    @Transactional
    public void storeReceived(Integer maND, Integer maDHCH) {
        complete(lockStoreOrder(maND, maDHCH));
    }

    // ---------------- Quản lý ----------------

    @Transactional(readOnly = true)
    public List<ChoQuanLy> forManager() {
        return returnRequestRepository.findAllByTrangThaiInOrderByNgayCapNhatAsc(
                        List.of(ReturnStatus.KHIEU_NAI.name(), ReturnStatus.CHAP_NHAN.name())).stream()
                .map(ChoQuanLy::from)
                .toList();
    }

    @Transactional
    public void managerAccept(Integer maDHCH, String phanHoi) {
        StoreOrder order = lockOrder(maDHCH);
        ReturnRequest yc = find(maDHCH);
        require(yc, "Yêu cầu này không ở trạng thái khiếu nại", ReturnStatus.KHIEU_NAI);
        yc.setPhanHoiQuanLy(phanHoi.trim());
        change(yc, ReturnStatus.CHAP_NHAN);
        businessNotificationService.returnDecided(order, true, phanHoi.trim());
        notifyAll(order);
    }

    @Transactional
    public void managerReject(Integer maDHCH, String phanHoi) {
        StoreOrder order = lockOrder(maDHCH);
        ReturnRequest yc = find(maDHCH);
        require(yc, "Yêu cầu này không ở trạng thái khiếu nại", ReturnStatus.KHIEU_NAI);
        yc.setPhanHoiQuanLy(phanHoi.trim());
        change(yc, ReturnStatus.TU_CHOI);
        businessNotificationService.returnDecided(order, false, phanHoi.trim());
        notifyAll(order);
    }

    /** Dùng khi khách đã gửi trả nhưng cửa hàng không bấm xác nhận. */
    @Transactional
    public void managerComplete(Integer maDHCH) {
        complete(lockOrder(maDHCH));
    }

    // ---------------------------------------------------------------

    private void complete(StoreOrder order) {
        ReturnRequest yc = find(order.getMaDHCH());
        require(yc, "Yêu cầu trả hàng chưa được chấp nhận", ReturnStatus.CHAP_NHAN);
        settlementService.settleReturnedByCustomer(order);
        change(yc, ReturnStatus.HOAN_TAT);
        businessNotificationService.returnCompleted(order);
        notifyAll(order);
    }

    private void change(ReturnRequest yc, ReturnStatus trangThai) {
        yc.setTrangThai(trangThai.name());
        yc.setNgayCapNhat(LocalDateTime.now());
        returnRequestRepository.save(yc);
    }

    private void notifyAll(StoreOrder order) {
        orderRealtimeService.notifyChanged(order);
        eventPublisher.publishEvent(new OperationsChangedEvent(OperationsChangedEvent.MODERATION));
    }

    private TomTat toSummary(ReturnRequest yc) {
        return TomTat.from(yc, returnPolicy.duocKhieuNai(yc));
    }

    private ReturnRequest find(Integer maDHCH) {
        return returnRequestRepository.findByDonHangCuaHang_MaDHCH(maDHCH)
                .orElseThrow(() -> new BusinessException("Đơn hàng không có yêu cầu trả hàng"));
    }

    private static void require(ReturnRequest yc, String thongBao, ReturnStatus trangThai) {
        if (!trangThai.name().equals(yc.getTrangThai())) {
            throw new BusinessException(thongBao);
        }
    }

    private StoreOrder lockOrder(Integer maDHCH) {
        return storeOrderRepository.findByIdForUpdate(maDHCH)
                .orElseThrow(() -> new BusinessException("Đơn hàng không tồn tại"));
    }

    // Trả cùng một thông báo khi đơn không thuộc về người gọi, để không lộ đơn của người khác.
    private StoreOrder lockCustomerOrder(Integer maND, Integer maDHCH) {
        StoreOrder order = lockOrder(maDHCH);
        if (order.getDonHang().getNguoiMua() == null
                || !maND.equals(order.getDonHang().getNguoiMua().getMaND())) {
            throw new BusinessException("Đơn hàng không tồn tại");
        }
        return order;
    }

    private StoreOrder lockStoreOrder(Integer maND, Integer maDHCH) {
        StoreOrder order = lockOrder(maDHCH);
        if (order.getCuaHang() == null || !maND.equals(order.getCuaHang().getChuShop().getMaND())) {
            throw new BusinessException("Đơn hàng không tồn tại");
        }
        return order;
    }

    private static String joinImages(List<String> urls) {
        if (urls == null || urls.isEmpty()) {
            return null;
        }
        for (String url : urls) {
            if (!url.trim().regionMatches(true, 0, "https://", 0, 8) || url.contains("\n")) {
                throw new BusinessException("Đường dẫn ảnh không hợp lệ");
            }
        }
        return String.join("\n", urls.stream().map(String::trim).toList());
    }
}
