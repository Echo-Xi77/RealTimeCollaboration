package com.example.collab.vo;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "权限视图")
public class PermissionVO {

    @Schema(description = "权限 ID")
    private Long id;
    @Schema(description = "权限代码")
    private String permCode;
    @Schema(description = "权限名称")
    private String permName;
    @Schema(description = "权限类型，1菜单，2按钮")
    private Integer permType;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPermCode() { return permCode; }
    public void setPermCode(String permCode) { this.permCode = permCode; }
    public String getPermName() { return permName; }
    public void setPermName(String permName) { this.permName = permName; }
    public Integer getPermType() { return permType; }
    public void setPermType(Integer permType) { this.permType = permType; }
}
