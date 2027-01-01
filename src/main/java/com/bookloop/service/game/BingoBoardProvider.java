package com.bookloop.service.game;

import com.bookloop.constant.game.TaskLevel;
import com.bookloop.entity.game.GameBoard;
import com.bookloop.entity.game.GameCell;
import com.bookloop.entity.game.GameSeason;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.game.GameBoardRepository;
import com.bookloop.repository.game.GameCellRepository;
import com.bookloop.repository.game.GameSeasonRepository;
import com.bookloop.repository.game.GameTaskRepository;
import com.bookloop.repository.identity.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

@Component
public class BingoBoardProvider {

    public static final String THIEU_NHIEM_VU =
            "Kho sách hiện chưa đủ để tạo " + BingoBoardRules.SO_O + " nhiệm vụ làm được. Bạn quay lại sau nhé";

    private final GameSeasonRepository seasonRepository;
    private final GameBoardRepository boardRepository;
    private final GameCellRepository cellRepository;
    private final GameTaskRepository taskRepository;
    private final UserRepository userRepository;
    private final BingoDataReader dataReader;
    private final TransactionTemplate newTransaction;
    private final Random random = new Random();

    public BingoBoardProvider(
            GameSeasonRepository seasonRepository,
            GameBoardRepository boardRepository,
            GameCellRepository cellRepository,
            GameTaskRepository taskRepository,
            UserRepository userRepository,
            BingoDataReader dataReader,
            PlatformTransactionManager transactionManager
    ) {
        this.seasonRepository = seasonRepository;
        this.boardRepository = boardRepository;
        this.cellRepository = cellRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.dataReader = dataReader;
        this.newTransaction = new TransactionTemplate(transactionManager);
        this.newTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public boolean ensureBoard(Integer maND) {
        LocalDateTime dauMua = BingoBoardRules.seasonStart(LocalDateTime.now());
        if (boardRepository.existsByNguoiChoi_MaNDAndMua_NgayBatDau(maND, dauMua)) {
            return false;
        }
        createSeason(dauMua);
        try {
            newTransaction.executeWithoutResult(status -> createBoard(maND, dauMua));
            return true;
        } catch (DataIntegrityViolationException ex) {
            if (boardRepository.existsByNguoiChoi_MaNDAndMua_NgayBatDau(maND, dauMua)) {
                return false;
            }
            throw ex;
        }
    }

    private void createSeason(LocalDateTime dauMua) {
        if (seasonRepository.findByNgayBatDau(dauMua).isPresent()) {
            return;
        }
        try {
            newTransaction.executeWithoutResult(status -> seasonRepository.saveAndFlush(GameSeason.builder()
                    .tenMua(BingoBoardRules.seasonName(dauMua))
                    .ngayBatDau(dauMua)
                    .ngayKetThuc(BingoBoardRules.seasonEnd(dauMua))
                    .build()));
        } catch (DataIntegrityViolationException ex) {
            if (seasonRepository.findByNgayBatDau(dauMua).isEmpty()) {
                throw ex;
            }
        }
    }

    private void createBoard(Integer maND, LocalDateTime dauMua) {
        LocalDateTime now = LocalDateTime.now();
        List<BookFacts> catalog = dataReader.catalogFor(maND);
        Map<BookFacts, PurchaseContext> available = dataReader.history(maND, dauMua).neuMuaBayGio(catalog, now);
        List<TaskSpec> pool = taskRepository.findAllByDangDungTrue().stream().map(TaskSpec::of).toList();

        GameBoard board = boardRepository.saveAndFlush(GameBoard.builder()
                .nguoiChoi(userRepository.getReferenceById(maND))
                .mua(seasonRepository.findByNgayBatDau(dauMua).orElseThrow())
                .ngayTao(now)
                .build());

        List<TaskLevel> layout = BingoBoardRules.layout(random);
        Set<String> used = new HashSet<>();
        List<GameCell> cells = new ArrayList<>();
        for (int viTri = 0; viTri < layout.size(); viTri++) {
            TaskSpec task = BingoTaskRules.pick(pool, layout.get(viTri), used, t -> feasible(t, available), random)
                    .orElseThrow(() -> new BusinessException(THIEU_NHIEM_VU));
            used.add(task.key());
            cells.add(GameCell.builder()
                    .bang(board)
                    .viTri(viTri)
                    .tieuDe(task.tieuDe())
                    .loai(task.loai())
                    .giaTri(task.giaTri())
                    .cap(task.cap())
                    .daMo(viTri == BingoBoardRules.O_DAU)
                    .build());
        }
        cellRepository.saveAll(cells);
    }

    static boolean feasible(TaskSpec task, Map<BookFacts, PurchaseContext> available) {
        return available.entrySet().stream().anyMatch(e -> BingoTaskRules.matches(task, e.getKey(), e.getValue()));
    }
}
