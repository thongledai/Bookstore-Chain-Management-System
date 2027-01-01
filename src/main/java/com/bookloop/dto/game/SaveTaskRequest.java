package com.bookloop.dto.game;

import com.bookloop.constant.game.TaskCondition;
import com.bookloop.constant.game.TaskLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SaveTaskRequest(
        @NotBlank(message = "Vui lòng nhập nội dung nhiệm vụ")
        @Size(max = 150, message = "Nội dung nhiệm vụ tối đa 150 ký tự")
        String tieuDe,
        @NotNull(message = "Vui lòng chọn loại điều kiện")
        TaskCondition loai,
        @Size(max = 50, message = "Giá trị tối đa 50 ký tự")
        String giaTri,
        @NotNull(message = "Vui lòng chọn cấp")
        TaskLevel cap,
        boolean dangDung
) {
}
