package com.bookloop.controller.catalog;

import com.bookloop.dto.catalog.BookPostResponse;
import com.bookloop.dto.common.ApiResponse;
import com.bookloop.dto.store.RejectRequest;
import com.bookloop.service.catalog.BookPostManagementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/management/posts")
@RequiredArgsConstructor
public class BookPostManagementController {

    private final BookPostManagementService service;

    @GetMapping
    public ApiResponse<List<BookPostResponse>> list() {
        return ApiResponse.success(service.forModeration());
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
