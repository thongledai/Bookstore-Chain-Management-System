package com.bookloop.controller.game;

import com.bookloop.dto.common.ApiResponse;
import com.bookloop.dto.game.BingoBookResponse;
import com.bookloop.dto.game.BingoStateResponse;
import com.bookloop.dto.game.GiftRequest;
import com.bookloop.dto.game.PlaceRequest;
import com.bookloop.security.store.StoreAccess;
import com.bookloop.service.game.BingoBoardProvider;
import com.bookloop.service.game.BingoBoardRules;
import com.bookloop.service.game.BingoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/bingo")
@RequiredArgsConstructor
public class BingoController {

    private final BingoBoardProvider boardProvider;
    private final BingoService bingoService;
    private final StoreAccess storeAccess;

    @GetMapping
    public ApiResponse<BingoStateResponse> state() {
        return ApiResponse.success(bingoService.state(player()));
    }

    @GetMapping("/books")
    public ApiResponse<List<BingoBookResponse>> suggestBooks(@RequestParam("viTri") int viTri) {
        return ApiResponse.success(bingoService.suggestBooks(player(), Math.clamp(viTri, 0, BingoBoardRules.SO_O - 1)));
    }

    @PostMapping("/books/{maSB}/place")
    public ApiResponse<BingoStateResponse> placeBook(
            @PathVariable("maSB") Integer maSB, @Valid @RequestBody PlaceRequest request) {
        return ApiResponse.success(bingoService.placeBook(player(), maSB, request.viTri()));
    }

    @PostMapping("/cards/{maThe}/swap")
    public ApiResponse<BingoStateResponse> swapTask(
            @PathVariable("maThe") Integer maThe, @Valid @RequestBody PlaceRequest request) {
        return ApiResponse.success(bingoService.swapTask(player(), maThe, request.viTri()));
    }

    @PostMapping("/cards/{maThe}/joker")
    public ApiResponse<BingoStateResponse> useJoker(
            @PathVariable("maThe") Integer maThe, @Valid @RequestBody PlaceRequest request) {
        return ApiResponse.success(bingoService.useJoker(player(), maThe, request.viTri()));
    }

    @PostMapping("/cards/{maThe}/gift")
    public ApiResponse<BingoStateResponse> giveCard(
            @PathVariable("maThe") Integer maThe, @Valid @RequestBody GiftRequest request) {
        return ApiResponse.success(
                bingoService.giveCard(player(), maThe, request.maTheTang(), request.email()));
    }

    @PostMapping("/rewards/{maPT}/open")
    public ApiResponse<BingoStateResponse> openReward(@PathVariable("maPT") Integer maPT) {
        return ApiResponse.success(bingoService.openReward(player(), maPT));
    }

    private Integer player() {
        Integer maND = storeAccess.requireCustomer();
        boardProvider.ensureBoard(maND);
        return maND;
    }
}
