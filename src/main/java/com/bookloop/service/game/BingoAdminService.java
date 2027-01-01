package com.bookloop.service.game;

import com.bookloop.constant.catalog.ReadingLevel;
import com.bookloop.constant.catalog.ReadingPurpose;
import com.bookloop.constant.game.RewardType;
import com.bookloop.constant.game.TaskCondition;
import com.bookloop.constant.game.TaskLevel;
import com.bookloop.dto.game.BingoAdminResponse;
import com.bookloop.dto.game.SaveRewardRequest;
import com.bookloop.dto.game.SaveTaskRequest;
import com.bookloop.entity.game.GameRewardConfig;
import com.bookloop.entity.game.GameTask;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.catalog.CategoryRepository;
import com.bookloop.repository.game.GameRewardConfigRepository;
import com.bookloop.repository.game.GameTaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class BingoAdminService {

    private final GameTaskRepository taskRepository;
    private final GameRewardConfigRepository configRepository;
    private final CategoryRepository categoryRepository;
    private final BingoDataReader dataReader;
    private final BingoTaskLabels taskLabels;

    @Transactional(readOnly = true)
    public BingoAdminResponse overview() {
        Map<String, String> categories = taskLabels.categoryNames();
        Map<BookFacts, PurchaseContext> available =
                new PurchaseHistory(List.of()).neuMuaBayGio(dataReader.catalog(), LocalDateTime.now());

        List<BingoAdminResponse.Task> tasks = taskRepository.findAll(Sort.by("maNV")).stream()
                .map(t -> {
                    TaskSpec spec = TaskSpec.of(t);
                    long soSach = available.entrySet().stream()
                            .filter(e -> BingoTaskRules.matches(spec, e.getKey(), e.getValue()))
                            .count();
                    return new BingoAdminResponse.Task(
                            t.getMaNV(), t.getTieuDe(), t.getLoai().name(), t.getGiaTri(),
                            BingoTaskLabels.shortLabel(spec, categories), t.getCap().name(), t.isDangDung(), soSach);
                })
                .toList();

        return new BingoAdminResponse(
                tasks,
                configRepository.findAllByOrderBySoOKhoAscMaCHTAsc().stream()
                        .map(c -> new BingoAdminResponse.Reward(
                                c.getMaCHT(), c.getSoOKho(), c.getLoai().name(), c.getTen(), c.getGiaTri(),
                                c.getDonToiThieu(), c.getSoNgayHan(), c.isDangDung()))
                        .toList(),
                Arrays.stream(TaskLevel.values())
                        .map(l -> new BingoAdminResponse.LevelSummary(l.name(), l.getNhan(), l.getSoO(), tasks.stream()
                                .filter(t -> t.cap().equals(l.name()) && t.dangDung() && t.soSachKhop() > 0)
                                .count()))
                        .toList(),
                Arrays.stream(TaskCondition.values())
                        .map(c -> new BingoAdminResponse.Condition(c.name(), c.getNhan(), c.getKieuGiaTri().name()))
                        .toList(),
                categoryRepository.findAll(Sort.by("tenDanhMuc")).stream()
                        .map(c -> new BingoAdminResponse.Option(String.valueOf(c.getMaDM()), c.getTenDanhMuc()))
                        .toList(),
                Arrays.stream(ReadingLevel.values())
                        .map(v -> new BingoAdminResponse.Option(v.name(), v.getNhan())).toList(),
                Arrays.stream(ReadingPurpose.values())
                        .map(v -> new BingoAdminResponse.Option(v.name(), v.getNhan())).toList(),
                Arrays.stream(RewardType.values())
                        .map(v -> new BingoAdminResponse.Option(v.name(), v.getNhan())).toList());
    }

    @Transactional
    public void saveTask(Integer maNV, SaveTaskRequest request) {
        String giaTri = BingoTaskRules.normalizeValue(request.loai(), request.giaTri(), categoryRepository::existsById)
                .orElseThrow(() -> new BusinessException("Giá trị không hợp lệ với loại điều kiện đã chọn"));
        taskRepository.findByLoaiAndGiaTri(request.loai(), giaTri)
                .filter(t -> !t.getMaNV().equals(maNV))
                .ifPresent(t -> {
                    throw new BusinessException("Đã có nhiệm vụ dùng điều kiện này: " + t.getTieuDe());
                });

        GameTask task = maNV == null ? new GameTask() : taskRepository.findById(maNV)
                .orElseThrow(() -> new BusinessException("Nhiệm vụ không tồn tại"));
        task.setTieuDe(request.tieuDe().trim());
        task.setLoai(request.loai());
        task.setGiaTri(giaTri);
        task.setCap(request.cap());
        task.setDangDung(request.dangDung());
        taskRepository.save(task);
    }

    @Transactional
    public void saveReward(Integer maCHT, SaveRewardRequest request) {
        GameRewardConfig config = maCHT == null ? new GameRewardConfig() : configRepository.findById(maCHT)
                .orElseThrow(() -> new BusinessException("Mức thưởng không tồn tại"));
        config.setSoOKho(request.soOKho());
        config.setLoai(request.loai());
        config.setTen(request.ten().trim());
        config.setGiaTri(request.giaTri());
        config.setDonToiThieu(request.donToiThieu());
        config.setSoNgayHan(request.soNgayHan());
        config.setDangDung(request.dangDung());
        configRepository.save(config);
    }
}
