package com.example.collab.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "更新角色请求")
public class RoleUpdateRequest {

    @NotBlank
    @Size(max = 50)
    @Schema(description = "角色名称", example = "审计员")
    private String roleName;

    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }
}
