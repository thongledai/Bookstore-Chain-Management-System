package com.bookloop.controller.catalog;

import com.bookloop.constant.catalog.ApprovalStatus;
import com.bookloop.constant.catalog.PostStyle;
import com.bookloop.constant.catalog.PostType;
import com.bookloop.dto.catalog.BookPostResponse;
import com.bookloop.dto.catalog.PageResponse;
import com.bookloop.dto.common.ApiResponse;
import com.bookloop.dto.store.RejectRequest;
import com.bookloop.service.catalog.BookPostManagementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/management/posts")
@RequiredArgsConstructor
public class BookPostManagementController {

    private final BookPostManagementService service;

    @GetMapping
    public ApiResponse<PageResponse<BookPostResponse>> list(
            @RequestParam PostType loai,
            @RequestParam(required = false) ApprovalStatus trangThaiDuyet,
            @RequestParam(required = false) PostStyle kieu,
            @RequestParam(required = false) String tuKhoa,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(service.forModeration(loai, trangThaiDuyet, kieu, tuKhoa, page, size));
    }

    @PostMapping("/{maBaiDang}/approve")
    public ApiResponse<BookPostResponse> approve(@PathVariable Integer maBaiDang) {
        return ApiResponse.success(service.approve(maBaiDang));
    }

    @PostMapping("/{maBaiDang}/reject")
    public ApiResponse<BookPostResponse> reject(
            @PathVariable Integer maBaiDang, @Valid @RequestBody RejectRequest request) {
        return ApiResponse.success(service.reject(maBaiDang, request.lyDo()));
    }
}
