package com.example.collab.service;

import com.example.collab.dto.RoleCreateRequest;
import com.example.collab.dto.RolePermissionsRequest;
import com.example.collab.dto.RoleUpdateRequest;
import com.example.collab.vo.PermissionVO;
import com.example.collab.vo.RoleVO;

import java.util.List;

public interface RoleService {
    List<RoleVO> listRoles();
    RoleVO create(RoleCreateRequest request);
    RoleVO update(Long roleId, RoleUpdateRequest request);
    void rebindPermissions(Long roleId, RolePermissionsRequest request);
    List<PermissionVO> listPermissions();
}
