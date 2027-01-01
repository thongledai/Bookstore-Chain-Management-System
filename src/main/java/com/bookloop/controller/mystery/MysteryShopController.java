package com.bookloop.controller.mystery;

import com.bookloop.dto.common.ApiResponse;
import com.bookloop.dto.mystery.MysteryQuantityRequest;
import com.bookloop.dto.mystery.MysteryShopResponse;
import com.bookloop.security.store.StoreAccess;
import com.bookloop.service.mystery.MysteryShopService;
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
@RequestMapping("/api/store/mystery")
@RequiredArgsConstructor
public class MysteryShopController {

    private final MysteryShopService shopService;
    private final StoreAccess storeAccess;

    @GetMapping
    public ApiResponse<MysteryShopResponse> overview() {
        return ApiResponse.success(shopService.overview(storeAccess.requireOwner()));
    }

    @PostMapping("/join")
    public ApiResponse<MysteryShopResponse> join() {
        shopService.join(storeAccess.requireOwner());
        return overview();
    }

    @PostMapping("/leave")
    public ApiResponse<MysteryShopResponse> leave() {
        shopService.leave(storeAccess.requireOwner());
        return overview();
    }

    @PutMapping("/books/{maSach}")
    public ApiResponse<MysteryShopResponse> setQuantity(
            @PathVariable("maSach") Integer maSach, @Valid @RequestBody MysteryQuantityRequest request) {
        shopService.setQuantity(storeAccess.requireOwner(), maSach, request.soLuong());
        return overview();
    }
}
