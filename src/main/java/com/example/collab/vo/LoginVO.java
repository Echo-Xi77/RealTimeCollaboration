package com.example.collab.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "登录结果")
public class LoginVO {

    @Schema(description = "JWT 令牌")
    private String token;
    @Schema(description = "用户 ID")
    private Long userId;
    @Schema(description = "登录名")
    private String username;
    @Schema(description = "显示名称")
    private String nickname;
    @Schema(description = "全局角色代码")
    private List<String> roles;

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public List<String> getRoles() { return roles; }
    public void setRoles(List<String> roles) { this.roles = roles; }
}
