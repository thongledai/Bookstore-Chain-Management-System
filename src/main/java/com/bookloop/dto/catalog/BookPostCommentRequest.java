package com.bookloop.dto.catalog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BookPostCommentRequest(
        @NotBlank(message = "Bình luận không được để trống")
        @Size(max = 500, message = "Bình luận tối đa 500 ký tự") String noiDung
) {
}
