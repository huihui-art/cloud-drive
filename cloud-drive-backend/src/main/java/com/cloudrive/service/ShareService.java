package com.cloudrive.service;

import com.cloudrive.model.entity.FileInfo;
import com.cloudrive.model.entity.ShareRecord;
import com.cloudrive.model.vo.ShareFileVO;

import java.time.LocalDateTime;

public interface ShareService {
    /**
     * 创建分享链接
     */
    ShareFileVO createShare(Long fileId, LocalDateTime expireTime, String password);

    /**
     * 访问分享文件
     */
    ShareFileVO accessShare(String shareCode, String password);

    /**
     * 检查分享是否过期
     */
    boolean isShareExpired(String shareCode);

    /**
     * 标记过期的分享记录
     */
    void markExpiredShares();
} 