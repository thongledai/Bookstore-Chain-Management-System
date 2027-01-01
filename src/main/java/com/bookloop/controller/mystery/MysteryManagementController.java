package com.bookloop.controller.mystery;

import com.bookloop.dto.common.ApiResponse;
import com.bookloop.dto.mystery.MysteryAdminResponse;
import com.bookloop.dto.mystery.SaveMysteryConfigRequest;
import com.bookloop.security.store.StoreAccess;
import com.bookloop.service.mystery.MysteryAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/management/mystery")
@RequiredArgsConstructor
public class MysteryManagementController {

    private final MysteryAdminService adminService;
    private final StoreAccess storeAccess;

    @GetMapping
    public ApiResponse<MysteryAdminResponse> overview() {
        storeAccess.requireModerator();
        return ApiResponse.success(adminService.overview());
    }

    @PutMapping("/config")
    public ApiResponse<MysteryAdminResponse> saveConfig(@Valid @RequestBody SaveMysteryConfigRequest request) {
        storeAccess.requireModerator();
        adminService.saveConfig(request);
        return overview();
    }
}
