package com.chenqian.desk.common;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** 数据库里存 DATETIME，接口上一律给毫秒时间戳，前端自己按当地时间显示 */
public final class Times {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private Times() {}

    public static LocalDateTime now() {
        // DATETIME(3) 只存到毫秒，这里先截掉，免得存进去和返回的差一点
        return ofMillis(System.currentTimeMillis());
    }

    public static LocalDateTime ofMillis(long ms) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), ZONE);
    }

    public static Long millis(LocalDateTime t) {
        return t == null ? null : t.atZone(ZONE).toInstant().toEpochMilli();
    }
}
