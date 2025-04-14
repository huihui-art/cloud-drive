package com.cloudrive.service;

import com.cloudrive.model.entity.User;
import com.cloudrive.model.vo.LoginVO;
import com.cloudrive.model.vo.RegisterVO;

public interface UserService {
    /**
     * 用户注册
     */
    void register(RegisterVO registerVO);

    /**
     * 用户登录
     */
    String login(LoginVO loginVO);

    /**
     * 用户登出
     */
    void logout();

    /**
     * 强制下线指定用户
     */
    void forceLogout(Long userId);
} 