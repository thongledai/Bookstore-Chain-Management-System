package com.bookloop.service.payment;

import com.bookloop.config.order.ReturnPolicy;
import com.bookloop.repository.order.ReturnRequestRepository;
import com.bookloop.repository.order.StoreOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Nhả khoản chi của một đơn, mỗi đơn một giao dịch để một đơn lỗi không chặn các đơn khác. */
@Service
@RequiredArgsConstructor
public class PayoutReleaseService {

    private final StoreOrderRepository storeOrderRepository;
    private final ReturnRequestRepository returnRequestRepository;
    private final TransferService transferService;
    private final ReturnPolicy returnPolicy;

    @Transactional
    public void release(Integer maDHCH) {
        // Khóa đơn trước, cùng thứ tự với ReturnService: khách gửi yêu cầu trả hàng sát giờ thì chỉ một bên thắng.
        storeOrderRepository.findByIdForUpdate(maDHCH)
                .filter(order -> returnRequestRepository.findByDonHangCuaHang_MaDHCH(maDHCH)
                        .map(yc -> !returnPolicy.dangXuLy(yc)).orElse(true))
                .ifPresent(transferService::releaseStorePayout);
    }
}
