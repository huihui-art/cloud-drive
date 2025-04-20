package com.cloudrive.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.redisson.api.RBlockingQueue;
import org.redisson.api.RDelayedQueue;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.cloudrive.common.exception.BusinessException;
import com.cloudrive.model.entity.FileInfo;
import com.cloudrive.model.entity.ShareRecord;
import com.cloudrive.model.entity.User;
import com.cloudrive.model.vo.ShareFileVO;
import com.cloudrive.repository.FileInfoRepository;
import com.cloudrive.repository.ShareRecordRepository;
import com.cloudrive.repository.UserRepository;
import com.cloudrive.service.ShareService;
import com.cloudrive.service.ShareTokenService;

import cn.dev33.satoken.stp.StpUtil;
import org.redisson.api.RBucket;
import java.util.concurrent.TimeUnit;

/**
 * 文件分享服务实现类
 */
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


    @Autowired
    private ShareTokenService shareTokenService;

    private static final String SHARE_QUEUE = "share:expire:queue";
    private static final String TOKEN_PREFIX = "share_token:";
    private static final long TOKEN_EXPIRE_TIME = 24 * 60 * 60; // 24小时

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
        shareRecord.setCreateTime(LocalDateTime.now());
        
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
        vo.setVisitCount(shareRecord.getVisitCount());
        vo.setCreateTime(shareRecord.getCreateTime());
        vo.setIsExpired(shareRecord.getIsExpired());
        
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
        // 获取所有过期的分享记录
        List<ShareRecord> expiredShares = shareRecordRepository.findByExpireTimeBeforeAndIsExpiredFalse(LocalDateTime.now());
        
        // 标记为过期
        for (ShareRecord share : expiredShares) {
            share.setIsExpired(true);
        }
        
        // 批量保存
        shareRecordRepository.saveAll(expiredShares);
    }

    @Override
    public List<ShareFileVO> getSharedFiles() {
        // 获取当前用户ID
        Long userId = StpUtil.getLoginIdAsLong();
        
        // 获取用户的所有分享记录
        List<ShareRecord> shareRecords = shareRecordRepository.findByUserIdOrderByCreateTimeDesc(userId);
        
        // 转换为VO对象
        return shareRecords.stream().map(share -> {
            ShareFileVO vo = new ShareFileVO();
            FileInfo file = share.getFile();
            
            vo.setShareCode(share.getShareCode());
            vo.setExpireTime(share.getExpireTime());
            vo.setHasPassword(share.getPassword() != null && !share.getPassword().isEmpty());
            vo.setFileId(file.getId());
            vo.setFilename(file.getFilename());
            vo.setFileSize(file.getFileSize());
            vo.setCreateTime(share.getCreateTime());
            vo.setVisitCount(share.getVisitCount());
            vo.setIsExpired(share.getIsExpired());
            
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void cancelShare(String shareCode) {
        // 获取当前用户ID
        Long userId = StpUtil.getLoginIdAsLong();
        
        // 获取分享记录
        ShareRecord shareRecord = shareRecordRepository.findByShareCode(shareCode)
                .orElseThrow(() -> new BusinessException("分享链接不存在"));
        
        // 验证权限
        if (!shareRecord.getUser().getId().equals(userId)) {
            throw new BusinessException("无权取消此分享");
        }
        
        // 从延时队列中移除
        RBlockingQueue<Long> blockingQueue = redissonClient.getBlockingQueue(SHARE_QUEUE);
        RDelayedQueue<Long> delayedQueue = redissonClient.getDelayedQueue(blockingQueue);
        delayedQueue.remove(shareRecord.getId());
        
        // 删除分享记录
        shareRecordRepository.delete(shareRecord);
        
        // 删除token
        shareTokenService.deleteShareToken(shareCode);
    }

    @Override
    public String generateShareToken(String shareCode, String password) {
        ShareRecord shareRecord = shareRecordRepository.findByShareCode(shareCode)
                .orElseThrow(() -> new BusinessException("分享链接不存在"));
        shareTokenService.validateShare(shareRecord, password);
        return shareTokenService.generateAndStoreToken(shareCode);
    }

    @Override
    public boolean validateShareToken(String shareCode, String token) {
        return shareTokenService.validateShareToken(shareCode, token);
    }

    @Override
    public ShareFileVO accessShareByToken(String shareCode, String token) {
        if (!validateShareToken(shareCode, token)) {
            throw new BusinessException("无效的访问令牌");
        }
        
        ShareRecord shareRecord = shareRecordRepository.findByShareCode(shareCode)
                .orElseThrow(() -> new BusinessException("分享链接不存在"));
        shareRecord.setVisitCount(shareRecord.getVisitCount() + 1);
        shareRecordRepository.save(shareRecord);
        
        return buildShareFileVO(shareRecord);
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

    private ShareFileVO buildShareFileVO(ShareRecord shareRecord) {
        FileInfo file = shareRecord.getFile();
        ShareFileVO vo = new ShareFileVO();
        vo.setShareCode(shareRecord.getShareCode());
        vo.setExpireTime(shareRecord.getExpireTime());
        vo.setHasPassword(shareRecord.getPassword() != null && !shareRecord.getPassword().isEmpty());
        vo.setFileId(file.getId());
        vo.setFilename(file.getFilename());
        vo.setFileSize(file.getFileSize());
        vo.setVisitCount(shareRecord.getVisitCount());
        vo.setCreateTime(shareRecord.getCreateTime());
        vo.setIsExpired(shareRecord.getIsExpired());
        return vo;
    }
} 