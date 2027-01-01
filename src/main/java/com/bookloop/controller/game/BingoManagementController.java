package com.bookloop.controller.game;

import com.bookloop.dto.common.ApiResponse;
import com.bookloop.dto.game.BingoAdminResponse;
import com.bookloop.dto.game.SaveRewardRequest;
import com.bookloop.dto.game.SaveTaskRequest;
import com.bookloop.security.store.StoreAccess;
import com.bookloop.service.game.BingoAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/management/bingo")
@RequiredArgsConstructor
public class BingoManagementController {

    private final BingoAdminService service;
    private final StoreAccess storeAccess;

    @GetMapping
    public ApiResponse<BingoAdminResponse> overview() {
        storeAccess.requireModerator();
        return ApiResponse.success(service.overview());
    }

    @PostMapping("/tasks")
    public ApiResponse<BingoAdminResponse> createTask(@Valid @RequestBody SaveTaskRequest request) {
        return saveTask(null, request);
    }

    @PutMapping("/tasks/{maNV}")
    public ApiResponse<BingoAdminResponse> updateTask(
            @PathVariable("maNV") Integer maNV, @Valid @RequestBody SaveTaskRequest request) {
        return saveTask(maNV, request);
    }

    @PostMapping("/rewards")
    public ApiResponse<BingoAdminResponse> createReward(@Valid @RequestBody SaveRewardRequest request) {
        return saveReward(null, request);
    }

    @PutMapping("/rewards/{maCHT}")
    public ApiResponse<BingoAdminResponse> updateReward(
            @PathVariable("maCHT") Integer maCHT, @Valid @RequestBody SaveRewardRequest request) {
        return saveReward(maCHT, request);
    }

    private ApiResponse<BingoAdminResponse> saveTask(Integer maNV, SaveTaskRequest request) {
        storeAccess.requireModerator();
        service.saveTask(maNV, request);
        return ApiResponse.success(service.overview());
    }

    private ApiResponse<BingoAdminResponse> saveReward(Integer maCHT, SaveRewardRequest request) {
        storeAccess.requireModerator();
        service.saveReward(maCHT, request);
        return ApiResponse.success(service.overview());
    }
}
