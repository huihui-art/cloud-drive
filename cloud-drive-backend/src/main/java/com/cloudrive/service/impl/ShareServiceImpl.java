package com.cloudrive.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.cloudrive.common.exception.BusinessException;
import com.cloudrive.model.entity.FileInfo;
import com.cloudrive.model.entity.ShareRecord;
import com.cloudrive.model.entity.User;
import com.cloudrive.model.vo.ShareFileVO;
import com.cloudrive.repository.FileInfoRepository;
import com.cloudrive.repository.ShareRecordRepository;
import com.cloudrive.repository.UserRepository;
import com.cloudrive.service.ShareService;
import org.redisson.api.RBlockingQueue;
import org.redisson.api.RDelayedQueue;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class ShareServiceImpl implements ShareService {

    @Autowired
    private ShareRecordRepository shareRecordRepository;

    @Autowired
    private FileInfoRepository fileInfoRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RedissonClient redissonClient;

    private static final String SHARE_QUEUE = "share:expire:queue";

    @Override
    @Transactional
    public ShareFileVO createShare(Long fileId, LocalDateTime expireTime, String password) {
        // 获取当前登录用户
        User currentUser = getCurrentUser();
        
        // 获取文件信息
        FileInfo file = fileInfoRepository.findById(fileId)
                .orElseThrow(() -> new BusinessException("文件不存在"));
        
        // 验证文件权限
        if (!file.getUser().getId().equals(currentUser.getId())) {
            throw new BusinessException("无权分享此文件");
        }
        
        // 生成分享码
        String shareCode = generateShareCode();
        
        // 创建分享记录
        ShareRecord shareRecord = new ShareRecord();
        shareRecord.setFile(file);
        shareRecord.setUser(currentUser);
        shareRecord.setShareCode(shareCode);
        shareRecord.setPassword(password);
        shareRecord.setExpireTime(expireTime);
        shareRecord.setIsExpired(false);
        shareRecord.setVisitCount(0);
        
        shareRecord = shareRecordRepository.save(shareRecord);
        
        // 添加到延时队列
        addToDelayedQueue(shareRecord.getId(), expireTime);
        
        // 返回分享信息
        ShareFileVO vo = new ShareFileVO();
        vo.setShareCode(shareCode);
        vo.setExpireTime(expireTime);
        vo.setHasPassword(password != null && !password.isEmpty());
        vo.setFileId(file.getId());
        vo.setFilename(file.getFilename());
        vo.setFileSize(file.getFileSize());
        
        return vo;
    }

    @Override
    @Transactional
    public ShareFileVO accessShare(String shareCode, String password) {
        // 获取分享记录
        ShareRecord shareRecord = shareRecordRepository.findByShareCode(shareCode)
                .orElseThrow(() -> new BusinessException("分享链接不存在"));
        
        // 检查是否过期
        if (shareRecord.getIsExpired() || shareRecord.getExpireTime().isBefore(LocalDateTime.now())) {
            throw new BusinessException("分享链接已过期");
        }
        
        // 验证密码
        if (shareRecord.getPassword() != null && !shareRecord.getPassword().isEmpty()) {
            if (password == null || !shareRecord.getPassword().equals(password)) {
                throw new BusinessException("密码错误");
            }
        }
        
        // 更新访问次数
        shareRecordRepository.incrementVisitCount(shareRecord.getId());
        
        // 返回分享信息
        FileInfo file = shareRecord.getFile();
        ShareFileVO vo = new ShareFileVO();
        vo.setShareCode(shareCode);
        vo.setExpireTime(shareRecord.getExpireTime());
        vo.setHasPassword(shareRecord.getPassword() != null && !shareRecord.getPassword().isEmpty());
        vo.setFileId(file.getId());
        vo.setFilename(file.getFilename());
        vo.setFileSize(file.getFileSize());
        
        return vo;
    }

    @Override
    public boolean isShareExpired(String shareCode) {
        ShareRecord shareRecord = shareRecordRepository.findByShareCode(shareCode)
                .orElseThrow(() -> new BusinessException("分享链接不存在"));
        
        return shareRecord.getIsExpired() || shareRecord.getExpireTime().isBefore(LocalDateTime.now());
    }

    @Override
    @Transactional
    public void markExpiredShares() {
        shareRecordRepository.markExpiredRecords(LocalDateTime.now());
    }

    private String generateShareCode() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private void addToDelayedQueue(Long shareId, LocalDateTime expireTime) {
        RBlockingQueue<Long> blockingQueue = redissonClient.getBlockingQueue(SHARE_QUEUE);
        RDelayedQueue<Long> delayedQueue = redissonClient.getDelayedQueue(blockingQueue);
        
        long delay = expireTime.toEpochSecond(java.time.ZoneOffset.UTC) - 
                    LocalDateTime.now().toEpochSecond(java.time.ZoneOffset.UTC);
        
        delayedQueue.offer(shareId, delay, java.util.concurrent.TimeUnit.SECONDS);
    }

    private User getCurrentUser() {
        Long userId = Long.parseLong(StpUtil.getLoginIdAsString());
        return userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }
} 