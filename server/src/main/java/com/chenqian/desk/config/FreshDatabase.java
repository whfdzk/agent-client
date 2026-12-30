package com.chenqian.desk.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 重新导入过数据库，就把 Redis 里自己的旧数据清掉。
 * 不清的话，编号又从头数，旧的登录凭证会对到新的人头上，今天用掉的 token 也会算到别人账上。
 * 怎么知道是新库：建表时间和上次记下的不一样。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FreshDatabase {

    private static final String MARK = "kf:database";

    private final JdbcTemplate jdbc;
    private final StringRedisTemplate redis;

    @PostConstruct
    void check() {
        String now = jdbc.queryForObject("""
                SELECT CONCAT(DATABASE(), ' ', MAX(CREATE_TIME)) FROM information_schema.tables
                WHERE table_schema = DATABASE() AND table_name = 'kf_user'""", String.class);
        if (now == null || now.equals(redis.opsForValue().get(MARK))) {
            return;
        }
        // 只删自己开头的键，同一个 Redis 里别的程序的数据不碰
        try (Cursor<String> keys = redis.scan(ScanOptions.scanOptions().match("kf:*").count(500).build())) {
            redis.delete(keys.stream().toList());
        }
        redis.opsForValue().set(MARK, now);
        log.info("数据库是新导入的，清掉了 Redis 里的旧数据，要重新登录");
    }
}
