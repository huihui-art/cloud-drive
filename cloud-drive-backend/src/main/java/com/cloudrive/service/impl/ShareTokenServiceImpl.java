package com.cloudrive.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.cloudrive.service.TokenService;
import com.cloudrive.service.ShareTokenService;
import com.cloudrive.model.entity.ShareRecord;
import com.cloudrive.common.exception.BusinessException;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class ShareTokenServiceImpl implements ShareTokenService {
    @Autowired
    private TokenService tokenService;

    private static final String TOKEN_PREFIX = "share_token:";
    private static final long TOKEN_EXPIRE_TIME = 24 * 60 * 60; // 24小时

    @Override
    public String generateAndStoreToken(String shareCode) {
        String token = UUID.randomUUID().toString();
        // 在token中嵌入shareCode，确保token与分享关联
        String tokenWithShareCode = shareCode + ":" + token;
        String key = TOKEN_PREFIX + shareCode;
        return tokenService.storeToken(key, tokenWithShareCode, TOKEN_EXPIRE_TIME);
    }

    @Override
    public boolean validateShareToken(String shareCode, String token) {
        String key = TOKEN_PREFIX + shareCode;
        String storedToken = tokenService.getToken(key);
        System.out.println("storedToken: " + storedToken);
        System.out.println("token: " + token);
        
        if (storedToken == null) {
            return false;
        }
        
        // 直接比较完整的token
        if (!storedToken.equals(token)) {
            return false;
        }
        
        // 延长token有效期
        tokenService.extendTokenExpire(key, TOKEN_EXPIRE_TIME);
        return true;
    }

    @Override
    public void deleteShareToken(String shareCode) {
        String key = TOKEN_PREFIX + shareCode;
        tokenService.deleteToken(key);
    }

    @Override
    public String getShareToken(String shareCode) {
        String key = TOKEN_PREFIX + shareCode;
        return tokenService.getToken(key);
    }

    @Override
    public void validateShare(ShareRecord share, String password) {
        if (share.getIsExpired() || share.getExpireTime().isBefore(LocalDateTime.now())) {
            throw new BusinessException("分享链接已过期");
        }
        
        if (share.getPassword() != null && !share.getPassword().isEmpty()) {
            if (password == null || !share.getPassword().equals(password)) {
                throw new BusinessException("密码错误");
            }
        }
    }
} 