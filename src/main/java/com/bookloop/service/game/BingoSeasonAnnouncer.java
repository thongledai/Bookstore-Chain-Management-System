package com.bookloop.service.game;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class BingoSeasonAnnouncer {

    private final BingoNotifier notifier;

    @Transactional
    public void newSeason(Integer maND, String tenMua) {
        notifier.send(maND, "BINGO_MUA_MOI", "Bingo đọc sách: " + tenMua + " đã bắt đầu",
                "Bạn có một bảng mới với " + BingoBoardRules.SO_O + " nhiệm vụ. Mở ô đầu tiên nhé.");
    }
}
