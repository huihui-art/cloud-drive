package com.cloudrive.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import com.cloudrive.redis.ShareTokenRedis;
import com.cloudrive.mapper.ShareMapper;
import com.cloudrive.redis.ShareQueueRedis;
import com.cloudrive.service.FileService;

import cn.dev33.satoken.stp.StpUtil;

/**
 * 文件分享服务实现类
 */
@Service
public class ShareServiceImpl implements ShareService {

    private static final Logger logger = LoggerFactory.getLogger(ShareServiceImpl.class);

    @Autowired
    private ShareRecordRepository shareRecordRepository;

    @Autowired
    private FileInfoRepository fileInfoRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ShareTokenRedis shareTokenRedis;

    @Autowired
    private ShareMapper shareMapper;

    @Autowired
    private ShareQueueRedis shareQueueRedis;

    @Autowired
    private FileService fileService;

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
        ShareRecord shareRecord = shareMapper.toShareRecord(file, currentUser, shareCode, password, expireTime);
        shareRecord = shareRecordRepository.save(shareRecord);
        
        // 添加到延时队列
        addToDelayedQueue(shareRecord.getId(), expireTime);
        
        // 返回分享信息
        return shareMapper.toShareFileVO(shareRecord);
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
        return shareMapper.toShareFileVO(shareRecord);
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
        return shareRecords.stream()
                .map(shareMapper::toShareFileVO)
                .collect(Collectors.toList());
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
        shareQueueRedis.removeFromDelayedQueue(shareRecord.getId());
        
        // 删除分享记录
        shareRecordRepository.delete(shareRecord);
        
        // 删除token
        shareTokenRedis.deleteToken(shareCode);
    }

    @Override
    public String generateShareToken(String shareCode, String password) {
        ShareRecord shareRecord = shareRecordRepository.findByShareCode(shareCode)
                .orElseThrow(() -> new BusinessException("分享链接不存在"));
        
        // 验证密码
        if (shareRecord.getPassword() != null && !shareRecord.getPassword().isEmpty()) {
            if (password == null || !shareRecord.getPassword().equals(password)) {
                throw new BusinessException("密码错误");
            }
        }
        
        return shareTokenRedis.generateAndStoreToken(shareCode);
    }

    @Override
    public boolean validateShareToken(String shareCode, String token) {
        return shareTokenRedis.validateToken(shareCode, token);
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
        
        return shareMapper.toShareFileVO(shareRecord);
    }

    @Override
    public byte[] downloadSharedFile(String shareCode, String token) throws IOException {
        // 验证token
        if (!validateShareToken(shareCode, token)) {
            logger.debug("Invalid token for share code: {}", shareCode);
            throw new BusinessException("无效的访问令牌");
        }

        // 获取分享记录
        ShareRecord shareRecord = shareRecordRepository.findByShareCode(shareCode)
                .orElseThrow(() -> new BusinessException("分享不存在"));

        // 获取文件信息
        FileInfo fileInfo = shareRecord.getFile();
        if (fileInfo == null) {
            throw new BusinessException("文件不存在");
        }

        logger.debug("Downloading shared file: id={}, path={}", fileInfo.getId(), fileInfo.getPath());
        
        // 使用getFileContent获取文件内容
        byte[] content = fileService.getFileContent(fileInfo.getId());
        logger.debug("File content size: {} bytes", content.length);
        
        return content;
    }

    @Override
    public String getFilename(String shareCode) {
        ShareRecord shareRecord = shareRecordRepository.findByShareCode(shareCode)
                .orElseThrow(() -> new RuntimeException("分享不存在"));

        FileInfo fileInfo = shareRecord.getFile();
        if (fileInfo == null) {
            throw new RuntimeException("文件不存在");
        }

        return fileInfo.getFilename();
    }

    private String generateShareCode() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private void addToDelayedQueue(Long shareId, LocalDateTime expireTime) {
        shareQueueRedis.addToDelayedQueue(shareId, expireTime);
    }

    private User getCurrentUser() {
        Long userId = Long.parseLong(StpUtil.getLoginIdAsString());
        return userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("当前用户不存在"));
    }
} 