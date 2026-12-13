package com.example.collab.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "角色及权限代码")
public class RoleVO {

    @Schema(description = "角色 ID")
    private Long id;
    @Schema(description = "角色代码")
    private String roleCode;
    @Schema(description = "角色名称")
    private String roleName;
    @Schema(description = "关联权限代码")
    private List<String> permCodes;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRoleCode() { return roleCode; }
    public void setRoleCode(String roleCode) { this.roleCode = roleCode; }
    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }
    public List<String> getPermCodes() { return permCodes; }
    public void setPermCodes(List<String> permCodes) { this.permCodes = permCodes; }
}
