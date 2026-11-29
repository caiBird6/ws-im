package com.caibird.im.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class TokenService {

    private final StringRedisTemplate redis;

    @Value("${jwt.expire}")
    private Long expire;

    private static final String KEY_PREFIX = "login:token:";

    /** 登录：把 token 记进登记簿，有效期跟 token 一样长 */
    public void save(Long userId, String token) {
        redis.opsForValue().set(KEY_PREFIX + userId, token, Duration.ofMillis(expire));
    }

    /** 校验：登记簿里那张，和手里这张是不是同一张 */
    public boolean isValid(Long userId, String token) {
        String cached = redis.opsForValue().get(KEY_PREFIX + userId);
        if (cached == null) {
            return false;
        }
        return cached.equals(token);
    }

    /** 退出：把登记划掉 */
    public void remove(Long userId) {
        redis.delete(KEY_PREFIX + userId);
    }
}
