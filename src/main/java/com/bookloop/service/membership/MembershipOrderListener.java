package com.bookloop.service.membership;

import com.bookloop.constant.order.OrderStatus;
import com.bookloop.repository.order.StoreOrderRepository;
import com.bookloop.service.order.OrderChangedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Set;

@Component
public class MembershipOrderListener {

    private static final Logger log = LoggerFactory.getLogger(MembershipOrderListener.class);
    private static final Set<String> TRANG_THAI_LIEN_QUAN =
            Set.of(OrderStatus.DA_GIAO.name(), OrderStatus.DA_HOAN_TRA.name());

    private final StoreOrderRepository storeOrderRepository;
    private final MemberGiftService giftService;
    private final TransactionTemplate newTransaction;

    public MembershipOrderListener(
            StoreOrderRepository storeOrderRepository,
            MemberGiftService giftService,
            PlatformTransactionManager transactionManager
    ) {
        this.storeOrderRepository = storeOrderRepository;
        this.giftService = giftService;
        this.newTransaction = new TransactionTemplate(transactionManager);
        this.newTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onOrderChanged(OrderChangedEvent event) {
        try {
            newTransaction.executeWithoutResult(status -> storeOrderRepository.findById(event.maDHCH())
                    .filter(o -> TRANG_THAI_LIEN_QUAN.contains(o.getTrangThaiDonHang()))
                    .map(o -> o.getDonHang().getNguoiMua())
                    .ifPresent(nguoiMua -> giftService.sync(nguoiMua.getMaND())));
        } catch (RuntimeException ex) {
            log.warn("Chưa cập nhật được mốc quà cho đơn #{}: {}", event.maDHCH(), ex.getMessage());
        }
    }
}
