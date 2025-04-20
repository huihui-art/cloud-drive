package com.cloudrive.controller;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.cloudrive.common.annotation.RateLimit;
import com.cloudrive.common.annotation.RateLimit.Dimension;
import com.cloudrive.common.result.Result;
import com.cloudrive.model.dto.ShareAccessDTO;
import com.cloudrive.model.dto.ShareCreateDTO;
import com.cloudrive.model.vo.ShareFileVO;
import com.cloudrive.service.ShareService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import com.cloudrive.common.exception.BusinessException;

/**
 * 分享管理
 */
@RestController
@RequestMapping("/api/shares")
public class ShareController {

    private static final Logger logger = LoggerFactory.getLogger(ShareController.class);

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
     * 验证分享密码并获取访问令牌
     */
    @PostMapping("/{shareCode}/verification")
    public Result<ShareFileVO> verifyShare(@PathVariable String shareCode, @RequestBody ShareAccessDTO dto) {
        // 验证密码并获取分享信息
        ShareFileVO shareFile = shareService.accessShare(shareCode, dto.getPassword());
        
        // 生成访问令牌
        String token = shareService.generateShareToken(shareCode, dto.getPassword());
        
        // 创建分享特定的Cookie
        HttpServletResponse response = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getResponse();
        ResponseCookie cookie = ResponseCookie.from("share_token_" + shareCode, token)
                .secure(true)
                .path("/")
                .maxAge(24 * 60 * 60) // 24小时
                .build();
        
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        
        logger.debug("Generated token for share code {}: {}", shareCode, token);
        return Result.success(shareFile);
    }

    /**
     * 访问分享文件
     */
    @PostMapping("/{shareCode}")
    @RateLimit(dimensions = {Dimension.IP}, permitsPerSecond = 10.0, timeout = 1000)
    public Result<ShareFileVO> getShare(@PathVariable String shareCode, @RequestBody(required = false) ShareAccessDTO dto) {
        // 从Cookie中获取令牌
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        Cookie[] cookies = request.getCookies();
        String token = null;
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (("share_token"+"_"+shareCode).equals(cookie.getName())) {
                    token = cookie.getValue();
                    break;
                }
            }
        }
        
        // 如果有令牌，尝试使用令牌访问
        if (token != null && shareService.validateShareToken(shareCode, token)) {
            logger.debug("Valid token found for share code: {}", shareCode);
            try {
                ShareFileVO shareFile = shareService.accessShareByToken(shareCode, token);
                return Result.success(shareFile);
            } catch (BusinessException e) {
                // 令牌无效，继续使用密码验证
            }
        }
        
        // 使用密码验证
        if (dto == null || dto.getPassword() == null) {
            throw new BusinessException("请提供访问密码");
        }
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
