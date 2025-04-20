package com.cloudrive.service;

public interface TokenService {
    String storeToken(String key, String token, long expireTime);
    boolean validateToken(String key, String token);
    void extendTokenExpire(String key, long expireTime);
    void deleteToken(String key);
    String getToken(String key);
} 