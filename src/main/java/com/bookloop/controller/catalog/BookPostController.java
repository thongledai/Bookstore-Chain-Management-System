package com.bookloop.controller.catalog;

import com.bookloop.constant.catalog.PostType;
import com.bookloop.dto.catalog.BookPostCommentRequest;
import com.bookloop.dto.catalog.BookPostCommentResponse;
import com.bookloop.dto.catalog.BookPostLikeResponse;
import com.bookloop.dto.catalog.BookPostResponse;
import com.bookloop.dto.catalog.PageResponse;
import com.bookloop.dto.common.ApiResponse;
import com.bookloop.filter.auth.JwtAuthenticationFilter.AuthenticatedUserDetails;
import com.bookloop.service.catalog.BookPostService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

/** Xem thì không cần đăng nhập, thả tim và bình luận thì cần */
@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class BookPostController {

    private final BookPostService postService;

    @GetMapping
    public ApiResponse<PageResponse<BookPostResponse>> list(
            @RequestParam(required = false) PostType loai,
            @RequestParam(required = false) Integer maSach,
            @RequestParam(required = false) Integer maCH,
            @RequestParam(defaultValue = "moi-nhat") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(postService.list(loai, maSach, maCH, sort, page, size, nguoiXem()));
    }

    @GetMapping("/liked")
    public ApiResponse<PageResponse<BookPostResponse>> liked(
            @RequestParam PostType loai,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ApiResponse.success(postService.liked(loai, page, size, nguoiDung()));
    }

    @GetMapping("/{maBaiDang}")
    public ApiResponse<BookPostResponse> get(@PathVariable Integer maBaiDang) {
        return ApiResponse.success(postService.get(maBaiDang, nguoiXem()));
    }

    @PutMapping("/{maBaiDang}/like")
    public ApiResponse<BookPostLikeResponse> like(@PathVariable Integer maBaiDang) {
        return ApiResponse.success(postService.setLike(maBaiDang, true, nguoiDung()));
    }

    @DeleteMapping("/{maBaiDang}/like")
    public ApiResponse<BookPostLikeResponse> unlike(@PathVariable Integer maBaiDang) {
        return ApiResponse.success(postService.setLike(maBaiDang, false, nguoiDung()));
    }

    @GetMapping("/{maBaiDang}/comments")
    public ApiResponse<PageResponse<BookPostCommentResponse>> comments(
            @PathVariable Integer maBaiDang,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(postService.comments(maBaiDang, page, size, nguoiXem()));
    }

    @PostMapping("/{maBaiDang}/comments")
    public ApiResponse<BookPostCommentResponse> comment(
            @PathVariable Integer maBaiDang, @Valid @RequestBody BookPostCommentRequest request) {
        return ApiResponse.success(postService.comment(maBaiDang, request.noiDung(), nguoiDung()));
    }

    @DeleteMapping("/comments/{maBinhLuan}")
    public ApiResponse<Void> deleteComment(@PathVariable Integer maBinhLuan) {
        postService.deleteComment(maBinhLuan, nguoiDung());
        return ApiResponse.success("Đã xóa bình luận");
    }

    private static AuthenticatedUserDetails nguoiXem() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getDetails() instanceof AuthenticatedUserDetails user
                ? user : null;
    }

    private static AuthenticatedUserDetails nguoiDung() {
        AuthenticatedUserDetails user = nguoiXem();
        if (user == null) {
            throw new AuthenticationCredentialsNotFoundException("Đăng nhập để thả tim và bình luận nhé");
        }
        return user;
    }
}
