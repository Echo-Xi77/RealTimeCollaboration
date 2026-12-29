package com.example.collab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.collab.common.BizException;
import com.example.collab.dto.LoginRequest;
import com.example.collab.dto.PasswordRequest;
import com.example.collab.dto.RegisterRequest;
import com.example.collab.event.CollabEventPublisher;
import com.example.collab.entity.RoleEntity;
import com.example.collab.entity.UserEntity;
import com.example.collab.entity.UserRoleEntity;
import com.example.collab.mapper.PermissionMapper;
import com.example.collab.mapper.RoleMapper;
import com.example.collab.mapper.UserMapper;
import com.example.collab.mapper.UserRoleMapper;
import com.example.collab.security.JwtUtil;
import com.example.collab.service.AuthService;
import com.example.collab.vo.AuthInfoVO;
import com.example.collab.vo.LoginVO;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;
    private final PermissionMapper permissionMapper;
    private final JwtUtil jwtUtil;
    private final CollabEventPublisher events;

    public AuthServiceImpl(UserMapper userMapper, RoleMapper roleMapper,
                           UserRoleMapper userRoleMapper, PermissionMapper permissionMapper,
                           JwtUtil jwtUtil, CollabEventPublisher events) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
        this.permissionMapper = permissionMapper;
        this.jwtUtil = jwtUtil;
        this.events = events;
    }

    @Override
    @Transactional
    public void register(RegisterRequest request) {
        validateRegistrationPassword(request.getPassword());
        if (userMapper.selectIncludingDeletedByUsername(request.getUsername()) != null) {
            throw new BizException(400, "用户名已存在");
        }

        RoleEntity userRole = roleMapper.selectActiveByCode("USER");
        if (userRole == null) {
            throw new BizException(500, "USER 角色未初始化");
        }

        UserEntity user = new UserEntity();
        user.setUsername(request.getUsername());
        user.setPassword(BCrypt.hashpw(request.getPassword(), BCrypt.gensalt()));
        user.setNickname(request.getNickname());
        user.setStatus(1);
        userMapper.insert(user);
        addOrRestoreRole(user.getId(), userRole.getId());
    }

    private void validateRegistrationPassword(String password) {
        if (password == null || password.length() < 8
                || !password.matches(".*[A-Za-z].*")
                || !password.matches(".*\\d.*")
                || password.equalsIgnoreCase("password123")
                || password.equalsIgnoreCase("12345678")) {
            throw new BizException(400, "密码至少 8 位，且必须同时包含字母和数字");
        }
    }

    @Override
    public LoginVO login(LoginRequest request) {
        UserEntity user = userMapper.selectOne(new LambdaQueryWrapper<UserEntity>()
                .eq(UserEntity::getUsername, request.getUsername()));
        if (user == null || user.getStatus() == null || user.getStatus() != 1
                || !BCrypt.checkpw(request.getPassword(), user.getPassword())) {
            throw new BizException(401, "用户名或密码错误");
        }

        LoginVO result = new LoginVO();
        result.setToken(jwtUtil.createToken(user.getId()));
        result.setUserId(user.getId());
        result.setUsername(user.getUsername());
        result.setNickname(user.getNickname());
        result.setRoles(userRoleMapper.selectRoleCodes(user.getId()));
        events.publish("LOGIN", user.getId(), null, user.getId());
        return result;
    }

    @Override
    public AuthInfoVO info(Long userId) {
        UserEntity user = getUser(userId);
        AuthInfoVO result = new AuthInfoVO();
        result.setUserId(user.getId());
        result.setUsername(user.getUsername());
        result.setNickname(user.getNickname());
        result.setAvatar(user.getAvatar());
        result.setRoles(userRoleMapper.selectRoleCodes(userId));
        result.setPermCodes(permissionMapper.selectCodesByUserId(userId));
        return result;
    }

    @Override
    @Transactional
    public void updatePassword(Long userId, PasswordRequest request) {
        UserEntity user = getUser(userId);
        if (!BCrypt.checkpw(request.getOldPassword(), user.getPassword())) {
            throw new BizException(400, "当前密码不正确");
        }
        user.setPassword(BCrypt.hashpw(request.getNewPassword(), BCrypt.gensalt()));
        userMapper.updateById(user);
    }

    private UserEntity getUser(Long userId) {
        UserEntity user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        return user;
    }

    private void addOrRestoreRole(Long userId, Long roleId) {
        UserRoleEntity existing = userRoleMapper.selectIncludingDeleted(userId, roleId);
        if (existing == null) {
            UserRoleEntity relation = new UserRoleEntity();
            relation.setUserId(userId);
            relation.setRoleId(roleId);
            userRoleMapper.insert(relation);
        } else if (existing.getDeleted() != null && existing.getDeleted() == 1) {
            userRoleMapper.restore(userId, roleId);
        }
    }
}
