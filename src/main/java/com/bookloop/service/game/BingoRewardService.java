package com.bookloop.service.game;

import com.bookloop.constant.game.CardStatus;
import com.bookloop.constant.game.CardType;
import com.bookloop.constant.game.LogType;
import com.bookloop.constant.game.RewardStatus;
import com.bookloop.constant.game.RewardType;
import com.bookloop.constant.game.TaskLevel;
import com.bookloop.constant.payment.DiscountType;
import com.bookloop.constant.payment.PromotionStatus;
import com.bookloop.constant.payment.VoucherType;
import com.bookloop.entity.game.GameBoard;
import com.bookloop.entity.game.GameCard;
import com.bookloop.entity.game.GameCell;
import com.bookloop.entity.game.GameReward;
import com.bookloop.entity.game.GameRewardConfig;
import com.bookloop.entity.payment.Promotion;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.catalog.BookRepository;
import com.bookloop.repository.game.GameCardRepository;
import com.bookloop.repository.game.GameRewardConfigRepository;
import com.bookloop.repository.game.GameRewardRepository;
import com.bookloop.repository.payment.PromotionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BingoRewardService {

    private static final String KY_TU_MA = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int DO_DAI_MA = 10;
    private static final int TY_LE_DOI = 45;
    private static final int TY_LE_JOKER = 25;

    private final GameCardRepository cardRepository;
    private final GameRewardRepository rewardRepository;
    private final GameRewardConfigRepository configRepository;
    private final PromotionRepository promotionRepository;
    private final BookRepository bookRepository;
    private final BingoNotifier notifier;
    private final BingoJournal journal;
    private final SecureRandom random = new SecureRandom();

    @Transactional(propagation = Propagation.MANDATORY)
    public void sync(GameBoard board, List<GameCell> cells) {
        syncCards(board, (int) cells.stream().filter(GameCell::isDaXong).count());
        syncLines(board, cells);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void open(GameReward reward, List<BookFacts> catalog) {
        if (reward.getTrangThai() != RewardStatus.CHUA_MO) {
            throw new BusinessException("Túi mù này đã được mở hoặc không còn hiệu lực");
        }
        List<BookFacts> choices = catalog.stream().filter(b -> b.gia().compareTo(reward.getGiaTri()) <= 0).toList();
        BigDecimal giaTri = reward.getGiaTri();
        if (!choices.isEmpty()) {
            BookFacts book = choices.get(random.nextInt(choices.size()));
            reward.setSach(bookRepository.getReferenceById(book.maSach()));
            giaTri = book.gia();
        }
        reward.setKhuyenMai(createVoucher(reward, DiscountType.CO_DINH, giaTri, giaTri));
        reward.setTrangThai(RewardStatus.DA_NHAN);
        rewardRepository.save(reward);
        journal.write(reward.getBang(), LogType.PHAN_THUONG, "Mở " + reward.getTen()
                + (reward.getSach() == null ? "" : ", bên trong là \"" + reward.getSach().getTenSach() + "\""));
    }

    private void syncCards(GameBoard board, int soOXong) {
        Integer maND = board.getNguoiChoi().getMaND();
        int daDat = soOXong / BingoBoardRules.SO_O_MOI_THE;
        Map<Integer, GameCard> byMoc = cardRepository.findAllByBangGoc_MaBang(board.getMaBang()).stream()
                .collect(Collectors.toMap(GameCard::getMoc, Function.identity()));

        List<GameCard> changed = new ArrayList<>();
        for (int moc = 1; moc <= daDat; moc++) {
            GameCard card = byMoc.get(moc);
            if (card == null) {
                changed.add(GameCard.builder()
                        .bangGoc(board)
                        .moc(moc)
                        .chuThe(board.getNguoiChoi())
                        .loai(randomCard())
                        .trangThai(CardStatus.CHUA_DUNG)
                        .build());
            } else if (card.getTrangThai() == CardStatus.DA_THU_HOI) {
                card.setTrangThai(CardStatus.CHUA_DUNG);
                changed.add(card);
            }
        }
        byMoc.values().stream()
                .filter(c -> c.getMoc() > daDat && c.getTrangThai() == CardStatus.CHUA_DUNG)
                .filter(c -> c.getChuThe().getMaND().equals(maND))
                .forEach(c -> {
                    c.setTrangThai(CardStatus.DA_THU_HOI);
                    changed.add(c);
                });
        cardRepository.saveAll(changed);
        for (GameCard card : changed) {
            boolean nhan = card.getTrangThai() == CardStatus.CHUA_DUNG;
            journal.write(board, nhan ? LogType.NHAN_THE : LogType.THU_HOI,
                    (nhan ? "Nhận thẻ " : "Trả hàng nên thu lại thẻ ") + BingoJournal.cardName(card.getLoai()));
        }
    }

    private void syncLines(GameBoard board, List<GameCell> cells) {
        Integer maND = board.getNguoiChoi().getMaND();
        Set<Integer> daXong = cells.stream().filter(GameCell::isDaXong).map(GameCell::getViTri)
                .collect(Collectors.toSet());
        Map<Integer, GameReward> byLine = rewardRepository
                .findAllByBang_MaBangOrderByDuongAsc(board.getMaBang()).stream()
                .collect(Collectors.toMap(GameReward::getDuong, Function.identity()));

        List<String> nhanDuoc = new ArrayList<>();
        List<String> biThu = new ArrayList<>();
        for (int duong = 0; duong < BingoBoardRules.DUONG.size(); duong++) {
            GameReward reward = byLine.get(duong);
            if (!BingoBoardRules.lineDone(duong, daXong)) {
                if (reward != null && revoke(reward)) {
                    biThu.add(reward.getTen());
                }
            } else if (reward == null) {
                create(board, duong, cells).ifPresent(r -> nhanDuoc.add(r.getTen()));
            } else if (reward.getTrangThai() == RewardStatus.DA_THU_HOI) {
                restore(reward);
                nhanDuoc.add(reward.getTen());
            }
        }
        nhanDuoc.forEach(ten -> journal.write(board, LogType.PHAN_THUONG, "Hoàn thành một đường, nhận " + ten));
        biThu.forEach(ten -> journal.write(board, LogType.THU_HOI, "Trả hàng nên thu lại " + ten));
        if (!nhanDuoc.isEmpty()) {
            notifier.send(maND, "BINGO_THUONG", "Bingo! Bạn hoàn thành một đường",
                    "Phần thưởng mới: " + String.join(", ", nhanDuoc) + ".");
        }
        if (!biThu.isEmpty()) {
            notifier.send(maND, "BINGO_THU_HOI", "Phần thưởng Bingo bị thu lại",
                    "Đơn đã trả hàng nên phần thưởng chưa dùng được thu lại: " + String.join(", ", biThu) + ".");
        }
    }

    private Optional<GameReward> create(GameBoard board, int duong, List<GameCell> cells) {
        long soOKho = BingoBoardRules.DUONG.get(duong).stream()
                .filter(viTri -> cells.get(viTri).getCap() == TaskLevel.KHO)
                .count();
        List<GameRewardConfig> matched = configRepository.findAllByDangDungTrueOrderBySoOKhoAscMaCHTAsc().stream()
                .filter(c -> c.getSoOKho() <= soOKho)
                .toList();
        if (matched.isEmpty()) {
            return Optional.empty();
        }
        Integer best = matched.get(matched.size() - 1).getSoOKho();
        List<GameRewardConfig> choices = matched.stream().filter(c -> Objects.equals(c.getSoOKho(), best)).toList();
        GameRewardConfig config = choices.get(random.nextInt(choices.size()));

        GameReward reward = GameReward.builder()
                .bang(board)
                .duong(duong)
                .loai(config.getLoai())
                .ten(config.getTen())
                .giaTri(config.getGiaTri())
                .donToiThieu(config.getDonToiThieu())
                .soNgayHan(config.getSoNgayHan())
                .trangThai(RewardStatus.CHUA_MO)
                .build();
        if (config.getLoai() != RewardType.TUI_MU) {
            DiscountType type = config.getLoai() == RewardType.FREESHIP
                    ? DiscountType.MIEN_PHI_SHIP : DiscountType.CO_DINH;
            reward.setKhuyenMai(createVoucher(reward, type, reward.getGiaTri(), reward.getDonToiThieu()));
            reward.setTrangThai(RewardStatus.DA_NHAN);
        }
        return Optional.of(rewardRepository.save(reward));
    }

    private boolean revoke(GameReward reward) {
        if (reward.getTrangThai() == RewardStatus.DA_THU_HOI) {
            return false;
        }
        if (reward.getKhuyenMai() != null) {
            Promotion voucher = lock(reward);
            voucher.setTrangThai(PromotionStatus.TAM_DUNG.name());
            promotionRepository.save(voucher);
            if (voucher.getDaSuDung() != null && voucher.getDaSuDung() > 0) {
                return false;
            }
        }
        reward.setTrangThai(RewardStatus.DA_THU_HOI);
        rewardRepository.save(reward);
        return true;
    }

    private void restore(GameReward reward) {
        if (reward.getKhuyenMai() == null) {
            reward.setTrangThai(RewardStatus.CHUA_MO);
        } else {
            Promotion voucher = lock(reward);
            voucher.setTrangThai(PromotionStatus.HOAT_DONG.name());
            voucher.setNgayKetThuc(LocalDateTime.now().plusDays(reward.getSoNgayHan()));
            promotionRepository.save(voucher);
            reward.setTrangThai(RewardStatus.DA_NHAN);
        }
        rewardRepository.save(reward);
    }

    private Promotion lock(GameReward reward) {
        return promotionRepository.findByIdForUpdate(reward.getKhuyenMai().getMaKM())
                .orElseThrow(() -> new BusinessException("Voucher của phần thưởng không tồn tại"));
    }

    private Promotion createVoucher(GameReward reward, DiscountType type, BigDecimal giaTri, BigDecimal donToiThieu) {
        LocalDateTime now = LocalDateTime.now();
        return promotionRepository.save(Promotion.builder()
                .code(newCode())
                .tenKhuyenMai("Thưởng Bingo: " + reward.getTen())
                .loaiVoucher(VoucherType.VOUCHER_SAN.name())
                .loaiGiamGia(type.name())
                .giaTriGiam(giaTri)
                .giaTriDonToiThieu(donToiThieu)
                .soLuong(1)
                .daSuDung(0)
                .ngayBatDau(now)
                .ngayKetThuc(now.plusDays(reward.getSoNgayHan()))
                .trangThai(PromotionStatus.HOAT_DONG.name())
                .maNguoiSoHuu(reward.getBang().getNguoiChoi().getMaND())
                .build());
    }

    private String newCode() {
        String code;
        do {
            StringBuilder builder = new StringBuilder("BINGO-");
            for (int i = 0; i < DO_DAI_MA; i++) {
                builder.append(KY_TU_MA.charAt(random.nextInt(KY_TU_MA.length())));
            }
            code = builder.toString();
        } while (promotionRepository.existsByCodeIgnoreCase(code));
        return code;
    }

    private CardType randomCard() {
        int roll = random.nextInt(100);
        if (roll < TY_LE_DOI) {
            return CardType.DOI;
        }
        return roll < TY_LE_DOI + TY_LE_JOKER ? CardType.JOKER : CardType.TANG;
    }
}
