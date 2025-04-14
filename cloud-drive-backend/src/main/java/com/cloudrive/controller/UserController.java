package com.cloudrive.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.cloudrive.common.result.Result;
import com.cloudrive.model.vo.LoginVO;
import com.cloudrive.model.vo.RegisterVO;
import com.cloudrive.service.UserService;

/**
 * 用户管理
 */                     
@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private UserService userService;

    /**
     * 注册
     */
    @PostMapping("/register")
    public Result<Void> register(@RequestBody RegisterVO registerVO) {
        try {
            userService.register(registerVO);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 登录
     */
    @PostMapping("/login")
    public Result<String> login(@RequestBody LoginVO loginVO) {
        try {
            String token = userService.login(loginVO);
            Result<String> result = Result.success(token);
            return result;
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 登出
     */
    @PostMapping("/logout")
    public Result<Void> logout() {
        try {
            userService.logout();
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 强制登出
     */ 
    @PostMapping("/forceLogout/{userId}")
    public Result<Void> forceLogout(@PathVariable Long userId) {
        try {
            userService.forceLogout(userId);
            return Result.success();
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
} 