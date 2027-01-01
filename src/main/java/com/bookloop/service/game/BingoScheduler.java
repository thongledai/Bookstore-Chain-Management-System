package com.bookloop.service.game;

import com.bookloop.repository.game.GameBoardRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class BingoScheduler {

    private static final Logger log = LoggerFactory.getLogger(BingoScheduler.class);

    private final GameBoardRepository boardRepository;
    private final BingoBoardProvider boardProvider;
    private final BingoService bingoService;
    private final BingoSeasonAnnouncer announcer;

    @Scheduled(
            fixedDelayString = "${marketplace.bingo.sync-interval-ms:3600000}",
            initialDelayString = "${marketplace.bingo.sync-initial-delay-ms:120000}"
    )
    public void syncBoards() {
        LocalDateTime dauMua = BingoBoardRules.seasonStart(LocalDateTime.now());
        Set<Integer> players = new LinkedHashSet<>(boardRepository.findPlayerIds(dauMua));
        players.addAll(boardRepository.findPlayerIds(dauMua.minusMonths(BingoBoardRules.THANG_MOI_MUA)));
        for (Integer maND : players) {
            try {
                if (boardProvider.ensureBoard(maND)) {
                    announcer.newSeason(maND, BingoBoardRules.seasonName(dauMua));
                }
                bingoService.syncPlayer(maND);
            } catch (RuntimeException ex) {
                log.warn("Chưa cập nhật được bảng Bingo của người dùng {}: {}", maND, ex.getMessage());
            }
        }
    }
}
