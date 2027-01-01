package com.bookloop.service.game;

import com.bookloop.constant.catalog.ReadingLevel;
import com.bookloop.constant.catalog.ReadingPurpose;
import com.bookloop.entity.catalog.Category;
import com.bookloop.repository.catalog.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class BingoTaskLabels {

    private final CategoryRepository categoryRepository;

    public Map<String, String> categoryNames() {
        return categoryRepository.findAll().stream()
                .collect(Collectors.toMap(c -> String.valueOf(c.getMaDM()), Category::getTenDanhMuc));
    }

    public static String shortLabel(TaskSpec task, Map<String, String> categories) {
        return switch (task.loai()) {
            case SO_TRANG_DUOI -> "Dưới " + number(task) + " trang";
            case SO_TRANG_TREN -> "Trên " + number(task) + " trang";
            case NAM_TRUOC -> "Trước " + task.giaTri();
            case NAM_TU -> "Từ " + task.giaTri();
            case GIA_DUOI -> "Dưới " + number(task) + " đ";
            case GIA_TREN -> "Trên " + number(task) + " đ";
            case DANH_MUC -> categories.getOrDefault(task.giaTri(), "Danh mục");
            case TRINH_DO -> ReadingLevel.valueOf(task.giaTri()).getNhan();
            case MUC_DICH -> ReadingPurpose.valueOf(task.giaTri()).getNhan();
            case SHOP_MOI -> "Shop mới";
            case TAC_GIA_MOI -> "Tác giả mới";
            case DANH_MUC_MOI -> "Danh mục mới";
            case SO_TUA_TRONG_DON -> task.giaTri() + " tựa một đơn";
        };
    }

    private static String number(TaskSpec task) {
        return String.format(Locale.US, "%,d", Long.parseLong(task.giaTri())).replace(',', '.');
    }
}
