package com.bookloop.controller.store;

import java.util.List;
import com.bookloop.dto.store.StoreChangeResponse;
import com.bookloop.dto.catalog.BookResponse;
import com.bookloop.dto.catalog.PageResponse;
import com.bookloop.dto.common.ApiResponse;
import com.bookloop.dto.store.ModerationSearchRequest;
import com.bookloop.dto.store.RejectRequest;
import com.bookloop.dto.store.StoreResponse;
import com.bookloop.service.store.StoreModerationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/store/moderation")
@RequiredArgsConstructor
public class StoreModerationController {

    private final StoreModerationService storeModerationService;

    @GetMapping("/stores")
    public ApiResponse<PageResponse<StoreResponse>> searchStores(
            @Valid @ModelAttribute ModerationSearchRequest request) {
        return ApiResponse.success(storeModerationService.searchStores(request));
    }

    @GetMapping("/stores/{maCH}")
    public ApiResponse<StoreResponse> getStoreDetail(@PathVariable Integer maCH) {
        return ApiResponse.success(storeModerationService.getStoreDetail(maCH));
    }

    @PostMapping("/stores/{maCH}/approve")
    public ApiResponse<StoreResponse> approveStore(@PathVariable Integer maCH) {
        return ApiResponse.success(storeModerationService.approveStore(maCH));
    }

    @PostMapping("/stores/{maCH}/reject")
    public ApiResponse<StoreResponse> rejectStore(
            @PathVariable Integer maCH, @Valid @RequestBody RejectRequest request) {
        return ApiResponse.success(storeModerationService.rejectStore(maCH, request));
    }

    @PostMapping("/stores/{maCH}/lock")
    public ApiResponse<StoreResponse> lockStore(
            @PathVariable Integer maCH, @Valid @RequestBody RejectRequest request) {
        return ApiResponse.success(storeModerationService.lockStoreSelling(maCH, request));
    }

    @PostMapping("/stores/{maCH}/unlock")
    public ApiResponse<StoreResponse> unlockStore(@PathVariable Integer maCH) {
        return ApiResponse.success(storeModerationService.unlockStoreSelling(maCH));
    }

    @GetMapping("/store-changes")
    public ApiResponse<List<StoreChangeResponse>> pendingChanges() {
        return ApiResponse.success(storeModerationService.pendingChanges());
    }

    @PostMapping("/store-changes/{maCH}/approve")
    public ApiResponse<StoreResponse> approveChange(@PathVariable Integer maCH) {
        return ApiResponse.success(storeModerationService.approveChange(maCH));
    }

    @PostMapping("/store-changes/{maCH}/reject")
    public ApiResponse<StoreResponse> rejectChange(
            @PathVariable Integer maCH, @Valid @RequestBody RejectRequest request) {
        return ApiResponse.success(storeModerationService.rejectChange(maCH, request));
    }

    @GetMapping("/books")
    public ApiResponse<PageResponse<BookResponse>> searchBooks(
            @Valid @ModelAttribute ModerationSearchRequest request) {
        return ApiResponse.success(storeModerationService.searchBooks(request));
    }

    @GetMapping("/books/{maSach}")
    public ApiResponse<BookResponse> getBookDetail(@PathVariable Integer maSach) {
        return ApiResponse.success(storeModerationService.getBookDetail(maSach));
    }

    @PostMapping("/books/{maSach}/approve")
    public ApiResponse<BookResponse> approveBook(@PathVariable Integer maSach) {
        return ApiResponse.success(storeModerationService.approveBook(maSach));
    }

    @PostMapping("/books/{maSach}/reject")
    public ApiResponse<BookResponse> rejectBook(
            @PathVariable Integer maSach, @Valid @RequestBody RejectRequest request) {
        return ApiResponse.success(storeModerationService.rejectBook(maSach, request));
    }
}