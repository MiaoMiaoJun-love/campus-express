package com.campus.express.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** 时间格式化：界面统一用 MM-dd HH:mm，导出/日志用 yyyy-MM-dd HH:mm:ss。 */
public final class Dates {
    public static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("MM-dd HH:mm");
    public static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    public static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private Dates() {
    }

    public static String shortOf(LocalDateTime t) {
        return t == null ? "" : SHORT.format(t);
    }

    public static String fullOf(LocalDateTime t) {
        return t == null ? "" : FULL.format(t);
    }

    public static String dayOf(LocalDateTime t) {
        return t == null ? "" : DAY.format(t);
    }
}
