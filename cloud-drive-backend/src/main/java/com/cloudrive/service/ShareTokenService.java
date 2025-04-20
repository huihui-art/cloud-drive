package com.cloudrive.service;

import com.cloudrive.model.entity.ShareRecord;

public interface ShareTokenService {
    String generateAndStoreToken(String shareCode);
    boolean validateShareToken(String shareCode, String token);
    void deleteShareToken(String shareCode);
    String getShareToken(String shareCode);
    void validateShare(ShareRecord share, String password);
} 