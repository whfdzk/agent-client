package com.chenqian.desk.common;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** 分页的小工具 */
public final class Pages {

    private Pages() {}

    /** 一页最多 100 条，免得有人传个一百万把数据库拖垮 */
    public static int size(int size) {
        return Math.max(1, Math.min(100, size));
    }

    public static int offset(int page, int size) {
        return (Math.max(1, page) - 1) * size(size);
    }

    /** 两个数都是算出来的整数，拼进 SQL 是安全的 */
    public static String limit(int page, int size) {
        return "LIMIT " + offset(page, size) + ", " + size(size);
    }

    /** 查出来是 Map 的行，把里面的时间换成毫秒时间戳 */
    public static List<Map<String, Object>> times(List<Map<String, Object>> rows) {
        rows.forEach(r -> r.replaceAll((k, v) -> v instanceof LocalDateTime t ? Times.millis(t) : v));
        return rows;
    }
}
