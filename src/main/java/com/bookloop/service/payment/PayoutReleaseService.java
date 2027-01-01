package com.bookloop.service.payment;

import com.bookloop.config.order.ReturnPolicy;
import com.bookloop.repository.order.ReturnRequestRepository;
import com.bookloop.repository.order.StoreOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Mỗi đơn một transaction, một đơn lỗi không kéo theo đơn khác */
@Service
@RequiredArgsConstructor
public class PayoutReleaseService {

    private final StoreOrderRepository storeOrderRepository;
    private final ReturnRequestRepository returnRequestRepository;
    private final TransferService transferService;
    private final ReturnPolicy returnPolicy;

    @Transactional
    public void release(Integer maDHCH) {
        // Khóa đơn trước như bên ReturnService, khách xin trả sát giờ thì chỉ một bên thắng
        storeOrderRepository.findByIdForUpdate(maDHCH)
                .filter(order -> returnRequestRepository.findByDonHangCuaHang_MaDHCH(maDHCH)
                        .map(yc -> !returnPolicy.dangXuLy(yc)).orElse(true))
                .ifPresent(transferService::releaseStorePayout);
    }
}
