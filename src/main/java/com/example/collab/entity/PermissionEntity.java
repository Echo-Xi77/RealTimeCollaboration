package com.example.collab.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;

@TableName("permission")
@Schema(description = "系统权限")
public class PermissionEntity extends BaseEntity {

    @Schema(description = "权限代码", example = "user:manage")
    private String permCode;

    @Schema(description = "权限名称")
    private String permName;

    @Schema(description = "权限类型，1菜单，2按钮")
    private Integer permType;

    public String getPermCode() { return permCode; }
    public void setPermCode(String permCode) { this.permCode = permCode; }
    public String getPermName() { return permName; }
    public void setPermName(String permName) { this.permName = permName; }
    public Integer getPermType() { return permType; }
    public void setPermType(Integer permType) { this.permType = permType; }
}
