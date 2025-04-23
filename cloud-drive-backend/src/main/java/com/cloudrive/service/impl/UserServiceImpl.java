package com.cloudrive.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.cloudrive.common.util.PasswordUtil;
import com.cloudrive.model.entity.User;
import com.cloudrive.model.dto.LoginDTO;
import com.cloudrive.model.dto.RegisterDTO;
import com.cloudrive.repository.UserRepository;
import com.cloudrive.service.UserService;
import com.cloudrive.common.enums.ErrorCode;
import com.cloudrive.common.util.ExceptionUtil;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * 用户服务实现类
 */
@Service
public class UserServiceImpl implements UserService {
    private static final Logger logger = LoggerFactory.getLogger(UserServiceImpl.class);

    private final UserRepository userRepository;

    public UserServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public void register(RegisterDTO registerDTO) {
        // 检查用户名是否已存在
        ExceptionUtil.throwIf(
            userRepository.findByUsername(registerDTO.getUsername()).isPresent(), 
            ErrorCode.USERNAME_EXISTS
        );

        // 检查邮箱是否已存在
        ExceptionUtil.throwIf(
            userRepository.findByEmail(registerDTO.getEmail()).isPresent(), 
            ErrorCode.EMAIL_EXISTS
        );

        // 创建新用户
        User user = new User();
        user.setUsername(registerDTO.getUsername());
        user.setPassword(PasswordUtil.encode(registerDTO.getPassword()));
        user.setEmail(registerDTO.getEmail());
        user.setStatus(1); // 1表示正常状态

        userRepository.save(user);
    }

    @Override
    public String login(LoginDTO loginDTO) {
        logger.info("开始处理登录请求，用户名：{}", loginDTO.getUsername());
        
        Optional<User> userOpt = userRepository.findByUsername(loginDTO.getUsername());
        if (userOpt.isEmpty()) {
            logger.warn("登录失败：用户名不存在，用户名：{}", loginDTO.getUsername());
            ExceptionUtil.throwBizException(ErrorCode.USER_NOT_FOUND);
        }

        User user = userOpt.get();
        if (!PasswordUtil.matches(loginDTO.getPassword(), user.getPassword())) {
            logger.warn("登录失败：密码错误，用户名：{}", loginDTO.getUsername());
            ExceptionUtil.throwBizException(ErrorCode.INVALID_PASSWORD);
        }

        if (user.getStatus() != 1) {
            logger.warn("登录失败：账号已被禁用，用户名：{}", loginDTO.getUsername());
            ExceptionUtil.throwBizException(ErrorCode.ACCOUNT_DISABLED);
        }

        // 登录
        StpUtil.login(user.getId());
        
        // 返回token
        String token = StpUtil.getTokenValue();
        logger.info("登录成功，用户名：{}，token：{}", loginDTO.getUsername(), token);
        return token;
    }

    @Override
    public void logout() {
        ExceptionUtil.throwIf(!StpUtil.isLogin(), ErrorCode.USER_NOT_LOGGED_IN);
        StpUtil.logout();
    }

    @Override
    public void forceLogout(Long userId) {
        ExceptionUtil.throwIf(!StpUtil.isLogin(), ErrorCode.USER_NOT_LOGGED_IN, "操作者未登录");
        // 强制指定用户下线
        StpUtil.logout(userId);
    }
} 