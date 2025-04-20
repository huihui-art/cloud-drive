package com.cloudrive.service.impl;

import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.cloudrive.service.TokenService;
import java.util.concurrent.TimeUnit;

@Service
public class RedisTokenService implements TokenService {
    @Autowired
    private RedissonClient redissonClient;

    @Override
    public String storeToken(String key, String token, long expireTime) {
        RBucket<String> bucket = redissonClient.getBucket(key);
        bucket.set(token, expireTime, TimeUnit.SECONDS);
        return token;
    }

    @Override
    public boolean validateToken(String key, String token) {
        if (token == null || token.isEmpty()) {
            return false;
        }
        RBucket<String> bucket = redissonClient.getBucket(key);
        String storedToken = bucket.get();
        return storedToken != null && storedToken.equals(token);
    }

    @Override
    public void extendTokenExpire(String key, long expireTime) {
        RBucket<String> bucket = redissonClient.getBucket(key);
        if (bucket.get() != null) {
            bucket.expire(expireTime, TimeUnit.SECONDS);
        }
    }

    @Override
    public void deleteToken(String key) {
        RBucket<String> bucket = redissonClient.getBucket(key);
        bucket.delete();
    }

    @Override
    public String getToken(String key) {
        RBucket<String> bucket = redissonClient.getBucket(key);
        return bucket.get();
    }
} 