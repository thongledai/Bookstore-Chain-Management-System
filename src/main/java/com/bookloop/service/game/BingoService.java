package com.bookloop.service.game;

import com.bookloop.constant.auth.AccountStatus;
import com.bookloop.constant.auth.Role;
import com.bookloop.constant.game.CardStatus;
import com.bookloop.constant.game.CardType;
import com.bookloop.constant.game.GameBookStatus;
import com.bookloop.constant.game.LogType;
import com.bookloop.constant.game.RewardStatus;
import com.bookloop.constant.game.TaskLevel;
import com.bookloop.dto.game.BingoBookResponse;
import com.bookloop.dto.game.BingoStateResponse;
import com.bookloop.entity.game.GameBoard;
import com.bookloop.entity.game.GameBook;
import com.bookloop.entity.game.GameCard;
import com.bookloop.entity.game.GameCell;
import com.bookloop.entity.game.GameReward;
import com.bookloop.entity.game.GameSeason;
import com.bookloop.entity.identity.User;
import com.bookloop.entity.payment.Promotion;
import com.bookloop.exception.common.BusinessException;
import com.bookloop.repository.game.GameBoardRepository;
import com.bookloop.repository.game.GameBookRepository;
import com.bookloop.repository.game.GameCardRepository;
import com.bookloop.repository.game.GameCellRepository;
import com.bookloop.repository.game.GameRewardConfigRepository;
import com.bookloop.repository.game.GameRewardRepository;
import com.bookloop.repository.game.GameTaskRepository;
import com.bookloop.repository.identity.AccountRepository;
import com.bookloop.repository.identity.UserRepository;
import com.bookloop.repository.order.OrderItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
public class BingoService {

    private static final int SO_SACH_GOI_Y = 12;

    private final GameBoardRepository boardRepository;
    private final GameCellRepository cellRepository;
    private final GameBookRepository bookRepository;
    private final GameCardRepository cardRepository;
    private final GameRewardRepository rewardRepository;
    private final GameRewardConfigRepository configRepository;
    private final GameTaskRepository taskRepository;
    private final OrderItemRepository orderItemRepository;
    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final BingoDataReader dataReader;
    private final BingoRewardService rewardService;
    private final BingoTaskLabels taskLabels;
    private final BingoNotifier notifier;
    private final BingoJournal journal;
    private final Random random = new Random();

    private record Play(
            Integer maND, GameBoard board, GameSeason season, List<GameCell> cells, List<GameBook> books,
            PurchaseHistory history, Map<Integer, PurchaseLine> lines, Map<BookFacts, PurchaseContext> available
    ) {
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void syncPlayer(Integer maND) {
        load(maND);
    }

    @Transactional
    public BingoStateResponse state(Integer maND) {
        return response(load(maND));
    }

    @Transactional
    public BingoStateResponse placeBook(Integer maND, Integer maSB, int viTri) {
        Play play = load(maND);
        GameBook book = play.books().stream()
                .filter(b -> b.getMaSB().equals(maSB) && b.getTrangThai() == GameBookStatus.CHUA_DUNG)
                .findFirst()
                .orElseThrow(() -> new BusinessException("Cuốn sách này đã được tính hoặc không còn dùng được"));
        GameCell cell = playableCell(play, viTri);
        if (!fits(play, book, cell)) {
            throw new BusinessException("Cuốn sách này không khớp nhiệm vụ của ô đã chọn");
        }
        complete(play, cell, book);
        return finish(play);
    }

    @Transactional
    public BingoStateResponse swapTask(Integer maND, Integer maThe, int viTri) {
        Play play = load(maND);
        GameCard card = ownedCard(play, maThe, CardType.DOI);
        GameCell cell = playableCell(play, viTri);
        String old = cell.getTieuDe();
        if (!replaceTask(play, cell)) {
            throw new BusinessException("Chưa có nhiệm vụ nào khác cùng cấp còn làm được. Thẻ của bạn vẫn được giữ");
        }
        use(card);
        journal.write(play.board(), LogType.DUNG_THE,
                "Dùng thẻ Đổi: \"" + old + "\" thành \"" + cell.getTieuDe() + "\"");
        return finish(play);
    }

    @Transactional
    public BingoStateResponse useJoker(Integer maND, Integer maThe, int viTri) {
        Play play = load(maND);
        GameCard card = ownedCard(play, maThe, CardType.JOKER);
        GameCell cell = playableCell(play, viTri);
        if (cell.getCap() == TaskLevel.KHO) {
            throw new BusinessException("Thẻ Joker không dùng được cho ô khó");
        }
        complete(play, cell, null);
        use(card);
        return finish(play);
    }

    @Transactional
    public BingoStateResponse giveCard(Integer maND, Integer maThe, Integer maTheTang, String email) {
        Play play = load(maND);
        GameCard giftCard = ownedCard(play, maThe, CardType.TANG);
        GameCard given = ownedCard(play, maTheTang, CardType.DOI, CardType.JOKER);
        User receiver = userRepository.findByEmail(email.trim())
                .filter(u -> accountRepository.findByNguoiDung_MaNDAndVaiTro(u.getMaND(), Role.KHACH_HANG.name())
                        .filter(a -> AccountStatus.HOAT_DONG.name().equals(a.getTrangThai())).isPresent())
                .orElseThrow(() -> new BusinessException("Không tìm thấy khách hàng dùng email này"));
        if (receiver.getMaND().equals(maND)) {
            throw new BusinessException("Bạn không thể tự tặng thẻ cho mình");
        }

        User sender = play.board().getNguoiChoi();
        given.setChuThe(receiver);
        given.setNguoiTang(sender);
        cardRepository.save(given);
        use(giftCard);
        notifier.send(receiver.getMaND(), "BINGO_TANG_THE", "Bạn được tặng một thẻ Bingo",
                sender.getHoTen() + " tặng bạn thẻ " + BingoJournal.cardName(given.getLoai())
                        + ". Dùng trước khi hết mùa nhé.");
        String tenThe = BingoJournal.cardName(given.getLoai());
        journal.write(play.board(), LogType.DUNG_THE, "Tặng thẻ " + tenThe + " cho " + receiver.getHoTen());
        boardRepository.findByNguoiChoi_MaNDAndMua_MaMua(receiver.getMaND(), play.season().getMaMua())
                .ifPresent(board -> journal.write(board, LogType.NHAN_THE,
                        sender.getHoTen() + " tặng bạn thẻ " + tenThe));
        return response(play);
    }

    @Transactional
    public BingoStateResponse openReward(Integer maND, Integer maPT) {
        Play play = load(maND);
        GameReward reward = rewardRepository.findByMaPTAndBang_MaBang(maPT, play.board().getMaBang())
                .orElseThrow(() -> new BusinessException("Phần thưởng không tồn tại"));
        rewardService.open(reward, List.copyOf(play.available().keySet()));
        return response(play);
    }

    @Transactional
    public List<BingoBookResponse> suggestBooks(Integer maND, int viTri) {
        Play play = load(maND);
        TaskSpec task = TaskSpec.of(playableCell(play, viTri));
        return play.available().entrySet().stream()
                .filter(e -> BingoTaskRules.matches(task, e.getKey(), e.getValue()))
                .map(Map.Entry::getKey)
                .sorted(Comparator.comparing(BookFacts::gia))
                .limit(SO_SACH_GOI_Y)
                .map(b -> new BingoBookResponse(b.maSach(), b.tenSach(), b.tacGia(), b.gia()))
                .toList();
    }

    private Play load(Integer maND) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime dauMua = BingoBoardRules.seasonStart(now);
        takeBackReturns(maND);

        GameBoard board = boardRepository.findForUpdate(maND, dauMua)
                .orElseThrow(() -> new BusinessException("Bảng chơi của mùa này chưa được tạo. Hãy tải lại trang"));
        GameSeason season = board.getMua();
        PurchaseHistory history = dataReader.history(maND, dauMua.minusMonths(BingoBoardRules.THANG_MOI_MUA));
        Play play = new Play(
                maND, board, season,
                cellRepository.findAllByBang_MaBangOrderByViTriAsc(board.getMaBang()),
                new ArrayList<>(bookRepository.findAllByBang_MaBangOrderByMaSBAsc(board.getMaBang())),
                history,
                history.lines().stream().collect(Collectors.toMap(PurchaseLine::maCTDH, Function.identity())),
                history.neuMuaBayGio(dataReader.catalogFor(maND), now));

        receiveDelivered(play);
        replaceImpossibleTasks(play);
        finishQuietly(play);
        return play;
    }

    private void takeBackReturns(Integer maND) {
        for (Integer maBang : bookRepository.findBoardIdsWithReturns(maND)) {
            GameBoard board = boardRepository.findByIdForUpdate(maBang).orElseThrow();
            List<GameCell> cells = cellRepository.findAllByBang_MaBangOrderByViTriAsc(maBang);
            for (GameBook book : bookRepository.findReturned(maBang)) {
                cells.stream()
                        .filter(c -> c.getSach() != null && c.getSach().getMaSB().equals(book.getMaSB()))
                        .forEach(c -> {
                            c.setDaXong(false);
                            c.setSach(null);
                            c.setNgayXong(null);
                            journal.write(board, LogType.THU_HOI,
                                    "Trả hàng nên ô \"" + c.getTieuDe() + "\" bị bỏ đánh dấu");
                        });
                book.setTrangThai(GameBookStatus.DA_THU_HOI);
                bookRepository.save(book);
            }
            cellRepository.saveAll(cells);
            rewardService.sync(board, cells);
        }
    }

    private void receiveDelivered(Play play) {
        Set<Integer> recorded = bookRepository.findOrderItemIds(play.maND());
        List<String> daTinh = new ArrayList<>();
        List<String> choChon = new ArrayList<>();
        for (PurchaseLine line : play.history().lines()) {
            if (!line.daGiao() || line.ngayGiao() == null || recorded.contains(line.maCTDH())
                    || line.ngayGiao().isBefore(play.season().getNgayBatDau())
                    || !line.ngayGiao().isBefore(play.season().getNgayKetThuc())) {
                continue;
            }
            GameBook book = bookRepository.save(GameBook.builder()
                    .bang(play.board())
                    .chiTiet(orderItemRepository.getReferenceById(line.maCTDH()))
                    .trangThai(GameBookStatus.CHUA_DUNG)
                    .build());
            play.books().add(book);

            List<GameCell> options = options(play, book);
            if (options.size() == 1) {
                complete(play, options.get(0), book);
                daTinh.add("\"" + line.sach().tenSach() + "\" vào ô \"" + options.get(0).getTieuDe() + "\"");
            } else if (options.size() > 1) {
                choChon.add("\"" + line.sach().tenSach() + "\"");
            }
        }
        if (!daTinh.isEmpty()) {
            notifier.send(play.maND(), "BINGO_HOAN_THANH", "Bảng Bingo có ô mới hoàn thành",
                    shorten("Đã tính " + String.join("; ", daTinh) + "."));
        }
        if (!choChon.isEmpty()) {
            notifier.send(play.maND(), "BINGO_CHON_O", "Chọn ô Bingo cho sách vừa nhận",
                    shorten(String.join(", ", choChon) + " khớp nhiều ô. Mời bạn chọn một ô."));
        }
    }

    private void replaceImpossibleTasks(Play play) {
        List<String> messages = new ArrayList<>();
        for (GameCell cell : play.cells()) {
            if (cell.isDaXong() || possible(play, cell)) {
                continue;
            }
            String old = cell.getTieuDe();
            if (replaceTask(play, cell) && cell.isDaMo()) {
                messages.add("\"" + old + "\" thành \"" + cell.getTieuDe() + "\"");
                journal.write(play.board(), LogType.DOI_NHIEM_VU,
                        "Đổi miễn phí \"" + old + "\" thành \"" + cell.getTieuDe() + "\"");
            }
        }
        if (!messages.isEmpty()) {
            notifier.send(play.maND(), "BINGO_DOI_NHIEM_VU", "Nhiệm vụ Bingo được đổi miễn phí",
                    shorten("Kho sách không còn đáp ứng được nên đã đổi " + String.join("; ", messages) + "."));
        }
    }

    private boolean possible(Play play, GameCell cell) {
        TaskSpec task = TaskSpec.of(cell);
        if (BingoBoardProvider.feasible(task, play.available())) {
            return true;
        }
        boolean coDonDangGiao = play.history().lines().stream()
                .filter(PurchaseLine::dangXuLy)
                .anyMatch(l -> BingoTaskRules.matches(task, l.sach(), play.history().luc(l)));
        return coDonDangGiao || play.books().stream()
                .filter(b -> b.getTrangThai() == GameBookStatus.CHUA_DUNG)
                .anyMatch(b -> fits(play, b, cell));
    }

    private boolean replaceTask(Play play, GameCell cell) {
        Set<String> used = play.cells().stream().map(c -> TaskSpec.of(c).key()).collect(Collectors.toSet());
        List<TaskSpec> pool = taskRepository.findAllByDangDungTrue().stream().map(TaskSpec::of).toList();
        return BingoTaskRules.pick(pool, cell.getCap(), used,
                t -> BingoBoardProvider.feasible(t, play.available()), random).map(task -> {
                    cell.setTieuDe(task.tieuDe());
                    cell.setLoai(task.loai());
                    cell.setGiaTri(task.giaTri());
                    return true;
                }).orElse(false);
    }

    private void complete(Play play, GameCell cell, GameBook book) {
        cell.setDaXong(true);
        cell.setDungJoker(book == null);
        cell.setSach(book);
        cell.setNgayXong(LocalDateTime.now());
        if (book != null) {
            book.setTrangThai(GameBookStatus.DA_DUNG);
            bookRepository.save(book);
        }
        journal.write(play.board(), LogType.HOAN_THANH, book == null
                ? "Dùng Joker hoàn thành ô \"" + cell.getTieuDe() + "\""
                : "Hoàn thành ô \"" + cell.getTieuDe() + "\" nhờ cuốn \"" + bookName(play, book) + "\"");
        BingoBoardRules.opensAfter(cell.getViTri()).forEach(viTri -> play.cells().get(viTri).setDaMo(true));
    }

    private BingoStateResponse finish(Play play) {
        finishQuietly(play);
        return response(play);
    }

    private void finishQuietly(Play play) {
        cellRepository.saveAll(play.cells());
        rewardService.sync(play.board(), play.cells());
    }

    private List<GameCell> options(Play play, GameBook book) {
        return play.cells().stream()
                .filter(c -> c.isDaMo() && !c.isDaXong() && fits(play, book, c))
                .toList();
    }

    private boolean fits(Play play, GameBook book, GameCell cell) {
        PurchaseLine line = play.lines().get(book.getChiTiet().getMaCTDH());
        return line != null && BingoTaskRules.matches(TaskSpec.of(cell), line.sach(), play.history().luc(line));
    }

    private GameCell playableCell(Play play, int viTri) {
        GameCell cell = play.cells().get(viTri);
        if (!cell.isDaMo()) {
            throw new BusinessException("Ô này chưa được mở");
        }
        if (cell.isDaXong()) {
            throw new BusinessException("Ô này đã hoàn thành");
        }
        return cell;
    }

    private GameCard ownedCard(Play play, Integer maThe, CardType... types) {
        GameCard card = cardRepository.findByIdForUpdate(maThe)
                .filter(c -> c.getChuThe().getMaND().equals(play.maND()))
                .filter(c -> c.getTrangThai() == CardStatus.CHUA_DUNG)
                .filter(c -> c.getBangGoc().getMua().getMaMua().equals(play.season().getMaMua()))
                .orElseThrow(() -> new BusinessException("Thẻ không còn dùng được"));
        if (!List.of(types).contains(card.getLoai())) {
            throw new BusinessException("Loại thẻ không đúng với thao tác này");
        }
        return card;
    }

    private void use(GameCard card) {
        card.setTrangThai(CardStatus.DA_DUNG);
        cardRepository.save(card);
    }

    private BingoStateResponse response(Play play) {
        Map<String, String> categories = taskLabels.categoryNames();
        Set<Integer> done = play.cells().stream().filter(GameCell::isDaXong).map(GameCell::getViTri)
                .collect(Collectors.toSet());
        return new BingoStateResponse(
                play.board().getMaBang(),
                play.season().getTenMua(),
                play.season().getNgayBatDau(),
                play.season().getNgayKetThuc(),
                Math.max(0, Duration.between(LocalDateTime.now(), play.season().getNgayKetThuc()).toSeconds()),
                play.cells().stream().map(c -> cellView(play, c, categories)).toList(),
                play.books().stream()
                        .filter(b -> b.getTrangThai() == GameBookStatus.CHUA_DUNG)
                        .filter(b -> play.lines().containsKey(b.getChiTiet().getMaCTDH()))
                        .map(b -> new BingoStateResponse.WaitingBook(
                                b.getMaSB(), bookName(play, b),
                                options(play, b).stream().map(GameCell::getViTri).toList()))
                        .toList(),
                cardRepository.findOwned(play.maND(), CardStatus.CHUA_DUNG, play.season().getMaMua()).stream()
                        .map(c -> new BingoStateResponse.Card(c.getMaThe(), c.getLoai().name(),
                                c.getNguoiTang() == null ? null : c.getNguoiTang().getHoTen()))
                        .toList(),
                rewardRepository.findAllByBang_MaBangOrderByDuongAsc(play.board().getMaBang()).stream()
                        .filter(r -> r.getTrangThai() != RewardStatus.DA_THU_HOI)
                        .map(BingoService::rewardView)
                        .toList(),
                configRepository.findAllByDangDungTrueOrderBySoOKhoAscMaCHTAsc().stream()
                        .map(c -> new BingoStateResponse.RewardTier(c.getSoOKho(), c.getTen()))
                        .toList(),
                IntStream.range(0, BingoBoardRules.DUONG.size())
                        .filter(duong -> BingoBoardRules.lineDone(duong, done))
                        .boxed()
                        .toList(),
                journal.latest(play.board().getMaBang()).stream()
                        .map(l -> new BingoStateResponse.Log(l.getLoai().name(), l.getNoiDung(), l.getThoiGian()))
                        .toList());
    }

    private static BingoStateResponse.Cell cellView(Play play, GameCell cell, Map<String, String> categories) {
        if (!cell.isDaMo()) {
            return new BingoStateResponse.Cell(cell.getViTri(), false, false, false, null, null, null, null);
        }
        return new BingoStateResponse.Cell(
                cell.getViTri(), true, cell.isDaXong(), cell.isDaXong() && cell.isDungJoker(),
                cell.getCap().name(), cell.getTieuDe(),
                BingoTaskLabels.shortLabel(TaskSpec.of(cell), categories),
                cell.getSach() == null ? null : bookName(play, cell.getSach()));
    }

    private static String bookName(Play play, GameBook book) {
        PurchaseLine line = play.lines().get(book.getChiTiet().getMaCTDH());
        return line == null ? null : line.sach().tenSach();
    }

    private static BingoStateResponse.Reward rewardView(GameReward reward) {
        Promotion voucher = reward.getKhuyenMai();
        return new BingoStateResponse.Reward(
                reward.getMaPT(), reward.getDuong(), reward.getLoai().name(), reward.getTen(),
                reward.getTrangThai().name(),
                voucher == null ? null : voucher.getCode(),
                voucher == null ? null : voucher.getNgayKetThuc(),
                voucher != null && voucher.getDaSuDung() != null && voucher.getDaSuDung() > 0,
                reward.getSach() == null ? null : reward.getSach().getMaSach(),
                reward.getSach() == null ? null : reward.getSach().getTenSach(),
                voucher == null ? null : voucher.getGiaTriGiam());
    }

    private static String shorten(String text) {
        return text.length() <= 400 ? text : text.substring(0, 397) + "...";
    }
}
