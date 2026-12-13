package com.example.collab.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Schema(description = "更新用户全局角色请求")
public class UserRoleRequest {

    @NotNull
    @Positive
    @Schema(description = "角色 ID", example = "2")
    private Long roleId;

    public Long getRoleId() { return roleId; }
    public void setRoleId(Long roleId) { this.roleId = roleId; }
}
