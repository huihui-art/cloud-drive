package com.cloudrive.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cloudrive.common.result.Result;
import com.cloudrive.model.vo.ShareFileVO;
import com.cloudrive.service.ShareService;

import cn.dev33.satoken.annotation.SaCheckLogin;

/**
 * 分享管理
 */
@RestController
@RequestMapping("/api/share")
public class ShareController {

    @Autowired
    private ShareService shareService;

    /**
     * 创建分享链接
     */ 
    @PostMapping("/create")
    @SaCheckLogin
    public Result<ShareFileVO> createShare(
            @RequestParam("fileId") Long fileId,
            @RequestParam("expireTime") String expireTime,
            @RequestParam(value = "password", required = false) String password) {
        ShareFileVO vo = shareService.createShare(
                fileId,
                java.time.LocalDateTime.parse(expireTime),
                password
        );
        return Result.success(vo);
    }


    /**
     * 通过分享码（shareCode）和密码（可选）访问分享的文件
     */
    @PostMapping("/access")
    public Result<ShareFileVO> accessShare(
            @RequestParam("shareCode") String shareCode,
            @RequestParam(value = "password", required = false) String password) {
        ShareFileVO shareFile = shareService.accessShare(shareCode, password);
        return Result.success(shareFile);
    }

    /**
     * 检查分享链接是否已过期
     */
    @GetMapping("/check")
    public Result<Boolean> checkShare(@RequestParam("shareCode") String shareCode) {
        boolean isExpired = shareService.isShareExpired(shareCode);
        return Result.success(!isExpired);
    }

    /**
     * 获取当前用户的所有分享文件列表
     */
    @GetMapping("/list")
    public Result<List<ShareFileVO>> getSharedFiles() {
        List<ShareFileVO> sharedFiles = shareService.getSharedFiles();
        return Result.success(sharedFiles);
    }

    /**
     * 取消分享
     */
    @DeleteMapping("/cancel")
    public Result<Void> cancelShare(@RequestParam("shareCode") String shareCode) {
        shareService.cancelShare(shareCode);
        return Result.success();
    }
}
