package com.example.collab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.collab.common.BizException;
import com.example.collab.common.PageVO;
import com.example.collab.entity.RoleEntity;
import com.example.collab.entity.UserEntity;
import com.example.collab.entity.UserRoleEntity;
import com.example.collab.mapper.RoleMapper;
import com.example.collab.mapper.UserMapper;
import com.example.collab.mapper.UserRoleMapper;
import com.example.collab.service.UserService;
import com.example.collab.vo.UserVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;

    public UserServiceImpl(UserMapper userMapper, RoleMapper roleMapper,
                           UserRoleMapper userRoleMapper) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
    }

    @Override
    public PageVO<UserVO> page(int pageNum, int pageSize, String keyword) {
        LambdaQueryWrapper<UserEntity> query = new LambdaQueryWrapper<UserEntity>()
                .like(keyword != null && !keyword.isBlank(), UserEntity::getUsername, keyword)
                .or(keyword != null && !keyword.isBlank())
                .like(keyword != null && !keyword.isBlank(), UserEntity::getNickname, keyword)
                .orderByDesc(UserEntity::getCreateTime);
        Page<UserEntity> page = userMapper.selectPage(new Page<>(pageNum, pageSize), query);
        List<UserVO> records = page.getRecords().stream().map(this::toUserVO).toList();
        return new PageVO<>(records, page.getTotal());
    }

    @Override
    @Transactional
    public void updateStatus(Long userId, Integer status) {
        UserEntity user = getUser(userId);
        user.setStatus(status);
        userMapper.updateById(user);
    }

    @Override
    @Transactional
    public void updateRole(Long userId, Long roleId) {
        if (userMapper.lockById(userId) == null) {
            throw new BizException(404, "用户不存在");
        }
        RoleEntity role = roleMapper.selectById(roleId);
        if (role == null) {
            throw new BizException(404, "角色不存在");
        }

        userRoleMapper.update(null, new LambdaUpdateWrapper<UserRoleEntity>()
                .eq(UserRoleEntity::getUserId, userId)
                .set(UserRoleEntity::getDeleted, 1));
        addOrRestoreRole(userId, roleId);
    }

    private UserEntity getUser(Long userId) {
        UserEntity user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        return user;
    }

    private UserVO toUserVO(UserEntity user) {
        UserVO result = new UserVO();
        result.setId(user.getId());
        result.setUsername(user.getUsername());
        result.setNickname(user.getNickname());
        result.setAvatar(user.getAvatar());
        result.setStatus(user.getStatus());
        result.setCreateTime(user.getCreateTime());
        result.setRoles(userRoleMapper.selectRoleCodes(user.getId()));
        return result;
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
