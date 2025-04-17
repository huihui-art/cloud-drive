package com.cloudrive.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.cloudrive.common.exception.BusinessException;
import com.cloudrive.common.util.PasswordUtil;
import com.cloudrive.model.entity.User;
import com.cloudrive.model.vo.LoginVO;
import com.cloudrive.model.vo.RegisterVO;
import com.cloudrive.repository.UserRepository;
import com.cloudrive.service.UserService;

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
    public void register(RegisterVO registerVO) {
        // 检查用户名是否已存在
        if (userRepository.findByUsername(registerVO.getUsername()).isPresent()) {
            throw new BusinessException("用户名已存在");
        }

        // 检查邮箱是否已存在
        if (userRepository.findByEmail(registerVO.getEmail()).isPresent()) {
            throw new BusinessException("邮箱已被注册");
        }

        // 创建新用户
        User user = new User();
        user.setUsername(registerVO.getUsername());
        user.setPassword(PasswordUtil.encode(registerVO.getPassword()));
        user.setEmail(registerVO.getEmail());
        user.setStatus(1); // 1表示正常状态

        userRepository.save(user);
    }

    @Override
    public String login(LoginVO loginVO) {
        logger.info("开始处理登录请求，用户名：{}", loginVO.getUsername());
        
        Optional<User> userOpt = userRepository.findByUsername(loginVO.getUsername());
        if (userOpt.isEmpty()) {
            logger.warn("登录失败：用户名不存在，用户名：{}", loginVO.getUsername());
            throw new BusinessException("用户名不存在");
        }

        User user = userOpt.get();
        if (!PasswordUtil.matches(loginVO.getPassword(), user.getPassword())) {
            logger.warn("登录失败：密码错误，用户名：{}", loginVO.getUsername());
            throw new BusinessException("密码错误");
        }

        if (user.getStatus() != 1) {
            logger.warn("登录失败：账号已被禁用，用户名：{}", loginVO.getUsername());
            throw new BusinessException("账号已被禁用");
        }

        // 登录
        StpUtil.login(user.getId());
        
        // 返回token
        String token = StpUtil.getTokenValue();
        logger.info("登录成功，用户名：{}，token：{}", loginVO.getUsername(), token);
        return token;
    }

    @Override
    public void logout() {
        if (!StpUtil.isLogin()) {
            throw new BusinessException("用户未登录");
        }
        StpUtil.logout();
    }

    @Override
    public void forceLogout(Long userId) {
        if (!StpUtil.isLogin()) {
            throw new BusinessException("操作者未登录");
        }
        // 强制指定用户下线
        StpUtil.logout(userId);
    }
} 