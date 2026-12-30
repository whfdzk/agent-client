package com.chenqian.desk.auth;

import com.chenqian.desk.common.Json;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Set;
import java.util.UUID;

/**
 * 登录凭证：一串随机字符，对应的人存在 Redis 里。
 * 没用 JWT，因为停用账号要能马上生效，JWT 发出去就收不回来。
 */
@Service
@RequiredArgsConstructor
public class TokenService {

    private static final Duration TTL = Duration.ofDays(7);

    private final StringRedisTemplate redis;

    public String create(LoginUser user) {
        String token = UUID.randomUUID().toString().replace("-", "");
        redis.opsForValue().set(key(token), Json.write(user), TTL);
        // 记下这个人有哪些凭证，停用账号时能一次全删掉
        redis.opsForSet().add(listKey(user.userId()), token);
        redis.expire(listKey(user.userId()), TTL);
        return token;
    }

    public LoginUser find(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        String json = redis.opsForValue().get(key(token));
        return json == null ? null : Json.read(json, LoginUser.class);
    }

    public void remove(String token, long userId) {
        redis.delete(key(token));
        redis.opsForSet().remove(listKey(userId), token);
    }

    public void removeAll(long userId) {
        Set<String> tokens = redis.opsForSet().members(listKey(userId));
        if (tokens != null) {
            tokens.forEach(t -> redis.delete(key(t)));
        }
        redis.delete(listKey(userId));
    }

    private String key(String token) {
        return "kf:token:" + token;
    }

    private String listKey(long userId) {
        return "kf:user-tokens:" + userId;
    }
}
