package com.bookloop.controller.catalog;

import com.bookloop.dto.catalog.BookMatchResponse;
import com.bookloop.dto.catalog.BookNeedRequest;
import com.bookloop.dto.catalog.BookResponse;
import com.bookloop.dto.catalog.PageResponse;
import com.bookloop.dto.catalog.BookSearchRequest;
import com.bookloop.dto.catalog.CategoryResponse;
import com.bookloop.service.catalog.BookRecommendService;
import com.bookloop.service.catalog.BookService;
import com.bookloop.dto.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/books")
public class BookController {

    private final BookService bookService;

    private final BookRecommendService bookRecommendService;

    public BookController(BookService bookService, BookRecommendService bookRecommendService) {
        this.bookService = bookService;
        this.bookRecommendService = bookRecommendService;
    }

    @GetMapping
    public ApiResponse<List<BookResponse>> getAll(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String category
    ) {
        return ApiResponse.success(bookService.searchPublicBooks(q, category));
    }

    @GetMapping("/search")
    public ApiResponse<PageResponse<BookResponse>> search(@ModelAttribute BookSearchRequest request) {
        return ApiResponse.success(bookService.search(request));
    }

    /** Tìm sách theo nhu cầu. Câu khách bỏ qua thì không gửi tham số đó. */
    @GetMapping("/recommend")
    public ApiResponse<List<BookMatchResponse>> recommend(@Valid @ModelAttribute BookNeedRequest request) {
        return ApiResponse.success(bookRecommendService.recommend(request));
    }

    @GetMapping("/{maSach}")
    public ApiResponse<BookResponse> getDetail(@PathVariable Integer maSach) {
        return ApiResponse.success(bookService.getDetail(maSach));
    }

    @GetMapping("/categories")
    public ApiResponse<List<CategoryResponse>> getCategories() {
        return ApiResponse.success(bookService.getCategories());
    }
}
