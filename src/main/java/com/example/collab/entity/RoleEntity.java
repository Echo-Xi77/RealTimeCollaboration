package com.example.collab.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;

@TableName("role")
@Schema(description = "全局角色")
public class RoleEntity extends BaseEntity {

    @Schema(description = "角色代码", example = "USER")
    private String roleCode;

    @Schema(description = "角色名称", example = "普通用户")
    private String roleName;

    public String getRoleCode() { return roleCode; }
    public void setRoleCode(String roleCode) { this.roleCode = roleCode; }
    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }
}
