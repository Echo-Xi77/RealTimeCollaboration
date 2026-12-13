package com.example.collab.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Validated
@Schema(description = "创建角色请求")
public class RoleCreateRequest {

    @NotBlank
    @Size(max = 20)
    @Schema(description = "角色代码", example = "AUDITOR")
    private String roleCode;

    @NotBlank
    @Size(max = 50)
    @Schema(description = "角色名称", example = "审计员")
    private String roleName;

    public String getRoleCode() { return roleCode; }
    public void setRoleCode(String roleCode) { this.roleCode = roleCode; }
    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }
}
