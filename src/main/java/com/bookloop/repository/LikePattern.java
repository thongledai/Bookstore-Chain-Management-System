package com.bookloop.repository;

import java.util.Locale;

public final class LikePattern {

    public static final char ESCAPE = '\\';

    private LikePattern() {
    }

    public static String contains(String tuKhoa) {
        String value = tuKhoa.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%")
                .replace("_", "\\_").replace("[", "\\[");
        return "%" + value + "%";
    }
}
