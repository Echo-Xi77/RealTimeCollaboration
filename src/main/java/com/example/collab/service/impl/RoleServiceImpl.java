package com.example.collab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.collab.common.BizException;
import com.example.collab.dto.RoleCreateRequest;
import com.example.collab.dto.RolePermissionsRequest;
import com.example.collab.dto.RoleUpdateRequest;
import com.example.collab.entity.PermissionEntity;
import com.example.collab.entity.RoleEntity;
import com.example.collab.entity.RolePermissionEntity;
import com.example.collab.mapper.PermissionMapper;
import com.example.collab.mapper.RoleMapper;
import com.example.collab.mapper.RolePermissionMapper;
import com.example.collab.service.RoleService;
import com.example.collab.vo.PermissionVO;
import com.example.collab.vo.RoleVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;

@Service
public class RoleServiceImpl implements RoleService {

    private final RoleMapper roleMapper;
    private final RolePermissionMapper rolePermissionMapper;
    private final PermissionMapper permissionMapper;

    public RoleServiceImpl(RoleMapper roleMapper, RolePermissionMapper rolePermissionMapper,
                           PermissionMapper permissionMapper) {
        this.roleMapper = roleMapper;
        this.rolePermissionMapper = rolePermissionMapper;
        this.permissionMapper = permissionMapper;
    }

    @Override
    public List<RoleVO> listRoles() {
        return roleMapper.selectList(new LambdaQueryWrapper<RoleEntity>()
                        .orderByAsc(RoleEntity::getId)).stream()
                .map(this::toRoleVO)
                .toList();
    }

    @Override
    @Transactional
    public RoleVO create(RoleCreateRequest request) {
        if (roleMapper.selectIncludingDeletedByCode(request.getRoleCode()) != null) {
            throw new BizException(400, "角色代码已存在");
        }
        RoleEntity role = new RoleEntity();
        role.setRoleCode(request.getRoleCode());
        role.setRoleName(request.getRoleName());
        roleMapper.insert(role);
        return toRoleVO(role);
    }

    @Override
    @Transactional
    public RoleVO update(Long roleId, RoleUpdateRequest request) {
        RoleEntity role = getRole(roleId);
        role.setRoleName(request.getRoleName());
        roleMapper.updateById(role);
        return toRoleVO(role);
    }

    @Override
    @Transactional
    public void rebindPermissions(Long roleId, RolePermissionsRequest request) {
        getRole(roleId);
        LinkedHashSet<Long> permissionIds = new LinkedHashSet<>(request.getPermIds());
        if (!permissionIds.isEmpty()) {
            long validCount = permissionMapper.selectCount(new LambdaQueryWrapper<PermissionEntity>()
                    .in(PermissionEntity::getId, permissionIds));
            if (validCount != permissionIds.size()) {
                throw new BizException(400, "权限列表包含不存在的权限");
            }
        }

        rolePermissionMapper.physicallyDeleteByRoleId(roleId);
        for (Long permissionId : permissionIds) {
            RolePermissionEntity relation = new RolePermissionEntity();
            relation.setRoleId(roleId);
            relation.setPermId(permissionId);
            relation.setDeleted(0);
            rolePermissionMapper.insert(relation);
        }
    }

    @Override
    public List<PermissionVO> listPermissions() {
        return permissionMapper.selectList(new LambdaQueryWrapper<PermissionEntity>()
                        .orderByAsc(PermissionEntity::getPermType)
                        .orderByAsc(PermissionEntity::getPermCode)).stream()
                .map(this::toPermissionVO)
                .toList();
    }

    private RoleEntity getRole(Long roleId) {
        RoleEntity role = roleMapper.selectById(roleId);
        if (role == null) {
            throw new BizException(404, "角色不存在");
        }
        return role;
    }

    private RoleVO toRoleVO(RoleEntity role) {
        RoleVO result = new RoleVO();
        result.setId(role.getId());
        result.setRoleCode(role.getRoleCode());
        result.setRoleName(role.getRoleName());
        result.setPermCodes(permissionMapper.selectCodesByRoleId(role.getId()));
        return result;
    }

    private PermissionVO toPermissionVO(PermissionEntity permission) {
        PermissionVO result = new PermissionVO();
        result.setId(permission.getId());
        result.setPermCode(permission.getPermCode());
        result.setPermName(permission.getPermName());
        result.setPermType(permission.getPermType());
        return result;
    }
}
