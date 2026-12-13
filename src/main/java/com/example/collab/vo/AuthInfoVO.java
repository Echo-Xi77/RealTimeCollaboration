package com.example.collab.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "当前用户信息")
public class AuthInfoVO {

    @Schema(description = "用户 ID")
    private Long userId;
    @Schema(description = "登录名")
    private String username;
    @Schema(description = "显示名称")
    private String nickname;
    @Schema(description = "头像地址")
    private String avatar;
    @Schema(description = "全局角色代码")
    private List<String> roles;
    @Schema(description = "菜单和按钮权限代码")
    private List<String> permCodes;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getAvatar() { return avatar; }
    public void setAvatar(String avatar) { this.avatar = avatar; }
    public List<String> getRoles() { return roles; }
    public void setRoles(List<String> roles) { this.roles = roles; }
    public List<String> getPermCodes() { return permCodes; }
    public void setPermCodes(List<String> permCodes) { this.permCodes = permCodes; }
}
