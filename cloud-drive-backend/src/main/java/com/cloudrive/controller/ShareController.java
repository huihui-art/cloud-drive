package com.cloudrive.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cloudrive.common.annotation.RateLimit;
import com.cloudrive.common.annotation.RateLimit.Dimension;
import com.cloudrive.common.result.Result;
import com.cloudrive.model.dto.ShareAccessDTO;
import com.cloudrive.model.dto.ShareCreateDTO;
import com.cloudrive.model.vo.ShareFileVO;
import com.cloudrive.service.ShareService;

/**
 * 分享管理
 */
@RestController
@RequestMapping("/api/shares")
public class ShareController {

    @Autowired
    private ShareService shareService;

    /**
     * 创建分享
     */ 
    @PostMapping
    // 限制用户和IP访问频率
    @RateLimit(dimensions = {Dimension.USER, Dimension.IP}, permitsPerSecond = 5.0, timeout = 1000)
    public Result<ShareFileVO> createShare(@RequestBody ShareCreateDTO dto) {
        ShareFileVO vo = shareService.createShare(
                dto.getFileId(),
                dto.getExpireTime(),
                dto.getPassword()
        );
        return Result.success(vo);
    }

    /**
     * 获取当前用户的所有分享
     */
    @GetMapping
    public Result<List<ShareFileVO>> getSharedFiles() {
        List<ShareFileVO> sharedFiles = shareService.getSharedFiles();
        return Result.success(sharedFiles);
    }

    /**
     * 获取分享详情
     */
    @GetMapping("/{shareCode}")
    // 限制IP访问频率
    @RateLimit(dimensions = {Dimension.IP}, permitsPerSecond = 10.0, timeout = 1000)
    public Result<ShareFileVO> getShare(@PathVariable String shareCode,@RequestParam(required = false) String password) {
        ShareFileVO shareFile = shareService.accessShare(shareCode, password);
        return Result.success(shareFile);
    }

    /**
     * 验证分享密码
     */
    @PostMapping("/{shareCode}/verification")
    public Result<ShareFileVO> verifyShare(@PathVariable String shareCode, @RequestBody ShareAccessDTO dto) {
        ShareFileVO shareFile = shareService.accessShare(shareCode, dto.getPassword());
        return Result.success(shareFile);
    }

    /**
     * 取消分享
     */
    @DeleteMapping("/{shareCode}")
    public Result<Void> cancelShare(@PathVariable String shareCode) {
        shareService.cancelShare(shareCode);
        return Result.success();
    }
}
