package com.cloudrive.common.exception;

import cn.dev33.satoken.exception.NotLoginException;

import com.cloudrive.common.result.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理器
 */
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 未登录异常
     */
    @ExceptionHandler(NotLoginException.class)
    public Result<Void> handleNotLoginException(NotLoginException e) {
        logger.error("Authentication error: {}", e.getMessage());
        return Result.error(401, "未登录或token无效");
    }

    /**
     * 限流异常
     */
    @ExceptionHandler(RateLimitExceededException.class)
    public Result<Void> handleRateLimitExceeded(RateLimitExceededException e) {
        return Result.error(429, "请求过于频繁，请稍后再试");
    }

    /**
     * 其他异常
     */ 
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        return Result.error(500, e.getMessage());
    }
} 