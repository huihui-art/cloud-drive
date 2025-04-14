package com.cloudrive.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.cloudrive.common.result.Result;
import com.cloudrive.model.vo.ShareFileVO;
import com.cloudrive.service.ShareService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/share")
public class ShareController {

    @Autowired
    private ShareService shareService;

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

    @GetMapping("/access")
    public Result<ShareFileVO> accessShare(
            @RequestParam("shareCode") String shareCode,
            @RequestParam(value = "password", required = false) String password) {
        ShareFileVO vo = shareService.accessShare(shareCode, password);
        return Result.success(vo);
    }

    @GetMapping("/check")
    public Result<Boolean> checkShare(@RequestParam("shareCode") String shareCode) {
        boolean isExpired = shareService.isShareExpired(shareCode);
        return Result.success(!isExpired);
    }
} 