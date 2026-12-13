package com.example.collab.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;

@TableName("role_permission")
@Schema(description = "角色权限关联")
public class RolePermissionEntity extends BaseEntity {

    @Schema(description = "角色 ID")
    private Long roleId;

    @Schema(description = "权限 ID")
    private Long permId;

    public Long getRoleId() { return roleId; }
    public void setRoleId(Long roleId) { this.roleId = roleId; }
    public Long getPermId() { return permId; }
    public void setPermId(Long permId) { this.permId = permId; }
}
