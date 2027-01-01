package com.bookloop.service.game;

import com.bookloop.constant.catalog.ReadingLevel;
import com.bookloop.constant.catalog.ReadingPurpose;
import com.bookloop.constant.game.TaskCondition;
import com.bookloop.constant.game.TaskLevel;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;

public final class BingoTaskRules {

    private static final int GIA_TRI_SO_TOI_DA = 100_000_000;

    private BingoTaskRules() {
    }

    public static boolean matches(TaskSpec task, BookFacts book, PurchaseContext context) {
        return switch (task.loai()) {
            case SO_TRANG_DUOI -> book.soTrang() != null && book.soTrang() < number(task);
            case SO_TRANG_TREN -> book.soTrang() != null && book.soTrang() > number(task);
            case NAM_TRUOC -> book.namXuatBan() != null && book.namXuatBan() < number(task);
            case NAM_TU -> book.namXuatBan() != null && book.namXuatBan() >= number(task);
            case GIA_DUOI -> book.gia() != null && book.gia().compareTo(BigDecimal.valueOf(number(task))) < 0;
            case GIA_TREN -> book.gia() != null && book.gia().compareTo(BigDecimal.valueOf(number(task))) > 0;
            case DANH_MUC -> book.maDM() != null && book.maDM() == number(task);
            case TRINH_DO -> book.trinhDo() != null && book.trinhDo().name().equals(task.giaTri());
            case MUC_DICH -> book.mucDich() != null
                    && Arrays.asList(book.mucDich().split(",")).contains(task.giaTri());
            case SHOP_MOI -> context.shopMoi();
            case TAC_GIA_MOI -> context.tacGiaMoi();
            case DANH_MUC_MOI -> context.danhMucMoi();
            case SO_TUA_TRONG_DON -> context.soTuaTrongDon() >= number(task);
        };
    }

    public static Optional<String> normalizeValue(TaskCondition loai, String giaTri, Predicate<Integer> coDanhMuc) {
        String value = giaTri == null ? "" : giaTri.trim();
        return switch (loai.getKieuGiaTri()) {
            case KHONG -> Optional.of("");
            case SO -> integer(value).filter(n -> n > 0 && n <= GIA_TRI_SO_TOI_DA).map(String::valueOf);
            case DANH_MUC -> integer(value).filter(coDanhMuc).map(String::valueOf);
            case TRINH_DO -> Arrays.stream(ReadingLevel.values()).map(Enum::name).filter(value::equals).findFirst();
            case MUC_DICH -> Arrays.stream(ReadingPurpose.values()).map(Enum::name).filter(value::equals).findFirst();
        };
    }

    public static Optional<TaskSpec> pick(
            Collection<TaskSpec> pool, TaskLevel cap, Set<String> dangDung, Predicate<TaskSpec> lamDuoc, Random random
    ) {
        List<TaskSpec> choices = new ArrayList<>(pool.stream()
                .filter(t -> t.cap() == cap && !dangDung.contains(t.key()))
                .filter(lamDuoc)
                .toList());
        return choices.isEmpty() ? Optional.empty() : Optional.of(choices.get(random.nextInt(choices.size())));
    }

    private static int number(TaskSpec task) {
        return Integer.parseInt(Objects.requireNonNull(task.giaTri()));
    }

    private static Optional<Integer> integer(String value) {
        try {
            return Optional.of(Integer.valueOf(value));
        } catch (NumberFormatException ex) {
            return Optional.empty();
        }
    }
}
