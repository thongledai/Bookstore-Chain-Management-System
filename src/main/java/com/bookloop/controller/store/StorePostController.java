package com.bookloop.controller.store;

import com.bookloop.constant.catalog.PostType;
import com.bookloop.dto.catalog.BookPostRequest;
import com.bookloop.dto.catalog.BookPostResponse;
import com.bookloop.dto.catalog.PageResponse;
import com.bookloop.dto.common.ApiResponse;
import com.bookloop.service.catalog.BookPostManagementService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/store/me/posts")
@RequiredArgsConstructor
public class StorePostController {

    private final BookPostManagementService service;

    @GetMapping
    public ApiResponse<PageResponse<BookPostResponse>> list(
            @RequestParam(required = false) PostType loai,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(service.myPosts(loai, page, size));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<BookPostResponse> create(@Valid @ModelAttribute BookPostRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @PostMapping(value = "/{maBaiDang}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<BookPostResponse> update(
            @PathVariable Integer maBaiDang, @Valid @ModelAttribute BookPostRequest request) {
        return ApiResponse.success(service.update(maBaiDang, request));
    }

    @DeleteMapping("/{maBaiDang}")
    public ApiResponse<Void> delete(@PathVariable Integer maBaiDang) {
        service.delete(maBaiDang);
        return ApiResponse.success("Đã xóa bài đăng");
    }
}
