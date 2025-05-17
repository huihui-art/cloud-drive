package com.cloudrive.redis;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class VerificationCodeRedis {
    private final StringRedisTemplate redisTemplate;
    private static final String VERIFICATION_CODE_PREFIX = "verification_code:";
    private static final long VERIFICATION_CODE_EXPIRE = 5; // 验证码有效期5分钟

    public VerificationCodeRedis(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void saveVerificationCode(String email, String code) {
        String key = VERIFICATION_CODE_PREFIX + email;
        redisTemplate.opsForValue().set(key, code, VERIFICATION_CODE_EXPIRE, TimeUnit.MINUTES);
    }

    public String getVerificationCode(String email) {
        String key = VERIFICATION_CODE_PREFIX + email;
        return redisTemplate.opsForValue().get(key);
    }

    public void deleteVerificationCode(String email) {
        String key = VERIFICATION_CODE_PREFIX + email;
        redisTemplate.delete(key);
    }
} 