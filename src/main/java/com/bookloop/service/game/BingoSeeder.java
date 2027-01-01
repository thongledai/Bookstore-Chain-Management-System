package com.bookloop.service.game;

import com.bookloop.constant.catalog.ReadingLevel;
import com.bookloop.constant.catalog.ReadingPurpose;
import com.bookloop.constant.game.RewardType;
import com.bookloop.constant.game.TaskCondition;
import com.bookloop.constant.game.TaskLevel;
import com.bookloop.entity.catalog.Category;
import com.bookloop.entity.game.GameRewardConfig;
import com.bookloop.entity.game.GameTask;
import com.bookloop.repository.catalog.CategoryRepository;
import com.bookloop.repository.game.GameBoardRepository;
import com.bookloop.repository.game.GameBookRepository;
import com.bookloop.repository.game.GameCardRepository;
import com.bookloop.repository.game.GameCellRepository;
import com.bookloop.repository.game.GameLogRepository;
import com.bookloop.repository.game.GameRewardConfigRepository;
import com.bookloop.repository.game.GameRewardRepository;
import com.bookloop.repository.game.GameTaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class BingoSeeder implements ApplicationRunner {

    private final GameTaskRepository taskRepository;
    private final GameRewardConfigRepository configRepository;
    private final CategoryRepository categoryRepository;
    private final GameBoardRepository boardRepository;
    private final GameCellRepository cellRepository;
    private final GameBookRepository bookRepository;
    private final GameCardRepository cardRepository;
    private final GameRewardRepository rewardRepository;
    private final GameLogRepository logRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (cellRepository.count() != boardRepository.count() * BingoBoardRules.SO_O
                || cellRepository.existsByViTriAndDaMoFalse(BingoBoardRules.O_DAU)) {
            logRepository.deleteAllInBatch();
            rewardRepository.deleteAllInBatch();
            cardRepository.deleteAllInBatch();
            cellRepository.deleteAllInBatch();
            bookRepository.deleteAllInBatch();
            boardRepository.deleteAllInBatch();
        }
        if (taskRepository.count() == 0) {
            taskRepository.saveAll(tasks(categoryRepository.findAll()));
        }
        if (configRepository.count() == 0) {
            configRepository.saveAll(List.of(
                    reward(0, RewardType.FREESHIP, "Freeship tối đa 20.000 đ", 20_000, 99_000),
                    reward(1, RewardType.VOUCHER, "Voucher 40.000 đ", 40_000, 150_000),
                    reward(2, RewardType.TUI_MU, "Túi mù sách đến 120.000 đ", 120_000, 0)));
        }
    }

    static List<GameTask> tasks(List<Category> categories) {
        List<GameTask> tasks = new ArrayList<>();
        add(tasks, TaskLevel.DE, TaskCondition.SO_TRANG_DUOI, "200", "Đọc một cuốn dưới 200 trang");
        add(tasks, TaskLevel.DE, TaskCondition.SO_TRANG_DUOI, "300", "Đọc một cuốn dưới 300 trang");
        add(tasks, TaskLevel.DE, TaskCondition.SO_TRANG_DUOI, "400", "Đọc một cuốn dưới 400 trang");
        add(tasks, TaskLevel.DE, TaskCondition.SO_TRANG_TREN, "200", "Đọc một cuốn trên 200 trang");
        add(tasks, TaskLevel.DE, TaskCondition.GIA_DUOI, "100000", "Mua một cuốn dưới 100.000 đ");
        add(tasks, TaskLevel.DE, TaskCondition.GIA_DUOI, "150000", "Mua một cuốn dưới 150.000 đ");
        add(tasks, TaskLevel.DE, TaskCondition.GIA_DUOI, "200000", "Mua một cuốn dưới 200.000 đ");
        add(tasks, TaskLevel.DE, TaskCondition.NAM_TU, "2015", "Chọn một cuốn in từ năm 2015");
        add(tasks, TaskLevel.DE, TaskCondition.MUC_DICH, ReadingPurpose.GIAI_TRI.name(), "Một cuốn để giải trí, thư giãn");
        add(tasks, TaskLevel.DE, TaskCondition.MUC_DICH, ReadingPurpose.QUA_TANG.name(), "Một cuốn hợp làm quà tặng");
        add(tasks, TaskLevel.DE, TaskCondition.TRINH_DO, ReadingLevel.CO_BAN.name(), "Một cuốn dễ đọc cho người mới");
        for (Category category : categories) {
            String name = category.getTenDanhMuc();
            add(tasks, TaskLevel.DE, TaskCondition.DANH_MUC, String.valueOf(category.getMaDM()),
                    "Một cuốn thuộc danh mục " + (name.length() > 100 ? name.substring(0, 100) : name));
        }

        add(tasks, TaskLevel.VUA, TaskCondition.SHOP_MOI, "", "Mua ở shop chưa mua trong mùa này");
        add(tasks, TaskLevel.VUA, TaskCondition.TAC_GIA_MOI, "", "Thử một tác giả chưa mua trong mùa này");
        add(tasks, TaskLevel.VUA, TaskCondition.DANH_MUC_MOI, "", "Thử một danh mục chưa mua trong mùa này");
        add(tasks, TaskLevel.VUA, TaskCondition.SO_TUA_TRONG_DON, "2", "Đặt 2 tựa khác nhau trong một đơn của shop");
        add(tasks, TaskLevel.VUA, TaskCondition.SO_TRANG_DUOI, "150", "Đọc một cuốn dưới 150 trang");
        add(tasks, TaskLevel.VUA, TaskCondition.SO_TRANG_TREN, "400", "Đọc một cuốn trên 400 trang");
        add(tasks, TaskLevel.VUA, TaskCondition.SO_TRANG_TREN, "500", "Đọc một cuốn trên 500 trang");
        add(tasks, TaskLevel.VUA, TaskCondition.NAM_TRUOC, "2020", "Chọn một cuốn in trước năm 2020");
        add(tasks, TaskLevel.VUA, TaskCondition.NAM_TU, "2022", "Chọn một cuốn in từ năm 2022");
        add(tasks, TaskLevel.VUA, TaskCondition.GIA_DUOI, "80000", "Săn một cuốn dưới 80.000 đ");
        add(tasks, TaskLevel.VUA, TaskCondition.MUC_DICH, ReadingPurpose.HOC_TAP.name(), "Một cuốn cho học tập, thi cử");
        add(tasks, TaskLevel.VUA, TaskCondition.MUC_DICH, ReadingPurpose.PHAT_TRIEN.name(), "Một cuốn phát triển bản thân");
        add(tasks, TaskLevel.VUA, TaskCondition.MUC_DICH, ReadingPurpose.CONG_VIEC.name(), "Một cuốn phục vụ công việc");
        add(tasks, TaskLevel.VUA, TaskCondition.TRINH_DO, ReadingLevel.TRUNG_BINH.name(), "Một cuốn cần quen chủ đề một chút");

        add(tasks, TaskLevel.KHO, TaskCondition.NAM_TRUOC, "1990", "Tìm một cuốn in trước năm 1990");
        add(tasks, TaskLevel.KHO, TaskCondition.NAM_TRUOC, "2010", "Tìm một cuốn in trước năm 2010");
        add(tasks, TaskLevel.KHO, TaskCondition.SO_TRANG_TREN, "800", "Chinh phục một cuốn trên 800 trang");
        add(tasks, TaskLevel.KHO, TaskCondition.SO_TRANG_TREN, "1000", "Chinh phục một cuốn trên 1.000 trang");
        add(tasks, TaskLevel.KHO, TaskCondition.SO_TRANG_DUOI, "120", "Tìm một cuốn mỏng dưới 120 trang");
        add(tasks, TaskLevel.KHO, TaskCondition.TRINH_DO, ReadingLevel.CHUYEN_SAU.name(), "Đọc một cuốn chuyên sâu");
        add(tasks, TaskLevel.KHO, TaskCondition.GIA_TREN, "300000", "Sưu tầm một cuốn trên 300.000 đ");
        add(tasks, TaskLevel.KHO, TaskCondition.SO_TUA_TRONG_DON, "4", "Đặt 4 tựa khác nhau trong một đơn của shop");
        return tasks;
    }

    private static void add(List<GameTask> tasks, TaskLevel cap, TaskCondition loai, String giaTri, String tieuDe) {
        tasks.add(GameTask.builder().tieuDe(tieuDe).loai(loai).giaTri(giaTri).cap(cap).dangDung(true).build());
    }

    private static GameRewardConfig reward(int soOKho, RewardType loai, String ten, long giaTri, long donToiThieu) {
        return GameRewardConfig.builder()
                .soOKho(soOKho)
                .loai(loai)
                .ten(ten)
                .giaTri(BigDecimal.valueOf(giaTri))
                .donToiThieu(BigDecimal.valueOf(donToiThieu))
                .soNgayHan(30)
                .dangDung(true)
                .build();
    }
}
