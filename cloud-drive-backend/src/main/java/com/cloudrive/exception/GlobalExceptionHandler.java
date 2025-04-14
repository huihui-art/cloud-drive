package com.cloudrive.exception;

import cn.dev33.satoken.exception.NotLoginException;
import com.cloudrive.common.result.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(NotLoginException.class)
    public Result<Void> handleNotLoginException(NotLoginException e) {
        logger.error("Authentication error: {}", e.getMessage());
        return Result.error(401, "未登录或token无效");
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        logger.error("Unexpected error", e);
        return Result.error(500, e.getMessage());
    }
} 