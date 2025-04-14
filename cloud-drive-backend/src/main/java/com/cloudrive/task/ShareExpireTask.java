package com.cloudrive.task;

import com.cloudrive.service.ShareService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ShareExpireTask {
    private static final Logger logger = LoggerFactory.getLogger(ShareExpireTask.class);

    @Autowired
    private ShareService shareService;

    /**
     * 每天凌晨2点执行一次
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void markExpiredShares() {
        logger.info("开始执行分享过期检查任务");
        try {
            shareService.markExpiredShares();
            logger.info("分享过期检查任务执行完成");
        } catch (Exception e) {
            logger.error("分享过期检查任务执行失败", e);
        }
    }
} 