package com.bookloop.service.game;

import com.bookloop.constant.order.OrderStatus;
import com.bookloop.entity.order.StoreOrder;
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
public class BingoOrderListener {

    private static final Logger log = LoggerFactory.getLogger(BingoOrderListener.class);
    private static final Set<String> TRANG_THAI_LIEN_QUAN =
            Set.of(OrderStatus.DA_GIAO.name(), OrderStatus.DA_HOAN_TRA.name());

    private final StoreOrderRepository storeOrderRepository;
    private final BingoBoardProvider boardProvider;
    private final BingoService bingoService;
    private final TransactionTemplate newTransaction;

    public BingoOrderListener(
            StoreOrderRepository storeOrderRepository,
            BingoBoardProvider boardProvider,
            BingoService bingoService,
            PlatformTransactionManager transactionManager
    ) {
        this.storeOrderRepository = storeOrderRepository;
        this.boardProvider = boardProvider;
        this.bingoService = bingoService;
        this.newTransaction = new TransactionTemplate(transactionManager);
        this.newTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onOrderChanged(OrderChangedEvent event) {
        try {
            Integer maND = newTransaction.execute(status -> buyerToSync(event.maDHCH()));
            if (maND != null) {
                boardProvider.ensureBoard(maND);
                bingoService.syncPlayer(maND);
            }
        } catch (RuntimeException ex) {
            log.warn("Chưa cập nhật được Bingo cho đơn #{}: {}", event.maDHCH(), ex.getMessage());
        }
    }

    private Integer buyerToSync(Integer maDHCH) {
        StoreOrder order = storeOrderRepository.findById(maDHCH).orElse(null);
        if (order == null || !TRANG_THAI_LIEN_QUAN.contains(order.getTrangThaiDonHang())
                || order.getDonHang().getNguoiMua() == null) {
            return null;
        }
        return order.getDonHang().getNguoiMua().getMaND();
    }
}
