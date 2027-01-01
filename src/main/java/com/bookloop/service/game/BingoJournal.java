package com.bookloop.service.game;

import com.bookloop.constant.game.CardType;
import com.bookloop.constant.game.LogType;
import com.bookloop.entity.game.GameBoard;
import com.bookloop.entity.game.GameLog;
import com.bookloop.repository.game.GameLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class BingoJournal {

    private static final int DO_DAI_TOI_DA = 600;

    private final GameLogRepository logRepository;

    public void write(GameBoard board, LogType loai, String noiDung) {
        logRepository.save(GameLog.builder()
                .bang(board)
                .loai(loai)
                .noiDung(noiDung.length() <= DO_DAI_TOI_DA ? noiDung : noiDung.substring(0, DO_DAI_TOI_DA))
                .thoiGian(LocalDateTime.now())
                .build());
    }

    public List<GameLog> latest(Integer maBang) {
        return logRepository.findTop50ByBang_MaBangOrderByMaLSDesc(maBang);
    }

    public static String cardName(CardType loai) {
        return switch (loai) {
            case DOI -> "Đổi";
            case JOKER -> "Joker";
            case TANG -> "Tặng";
        };
    }
}
