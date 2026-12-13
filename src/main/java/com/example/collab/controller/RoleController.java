package com.example.collab.controller;

import com.example.collab.common.Result;
import com.example.collab.dto.RoleCreateRequest;
import com.example.collab.dto.RolePermissionsRequest;
import com.example.collab.dto.RoleUpdateRequest;
import com.example.collab.security.RequirePerm;
import com.example.collab.service.RoleService;
import com.example.collab.vo.PermissionVO;
import com.example.collab.vo.RoleVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Validated
@RestController
@RequirePerm("role:manage")
@Tag(name = "角色与权限")
public class RoleController {

    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @GetMapping("/api/roles")
    @Operation(summary = "查询角色及权限代码")
    public Result<List<RoleVO>> listRoles() {
        return Result.success(roleService.listRoles());
    }

    @PostMapping("/api/roles")
    @Operation(summary = "创建角色")
    public Result<RoleVO> create(@Valid @RequestBody RoleCreateRequest request) {
        return Result.success(roleService.create(request));
    }

    @PutMapping("/api/roles/{id}")
    @Operation(summary = "更新角色名称")
    public Result<RoleVO> update(@PathVariable Long id,
                                 @Valid @RequestBody RoleUpdateRequest request) {
        return Result.success(roleService.update(id, request));
    }

    @PutMapping("/api/roles/{id}/permissions")
    @Operation(summary = "重绑角色权限")
    public Result<Void> rebindPermissions(@PathVariable Long id,
                                          @Valid @RequestBody RolePermissionsRequest request) {
        roleService.rebindPermissions(id, request);
        return Result.success();
    }

    @GetMapping("/api/permissions")
    @Operation(summary = "查询全部权限")
    public Result<List<PermissionVO>> listPermissions() {
        return Result.success(roleService.listPermissions());
    }
}
