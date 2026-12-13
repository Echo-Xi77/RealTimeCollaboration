package com.example.collab.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "用户管理视图")
public class UserVO {

    @Schema(description = "用户 ID")
    private Long id;
    @Schema(description = "登录名")
    private String username;
    @Schema(description = "显示名称")
    private String nickname;
    @Schema(description = "头像地址")
    private String avatar;
    @Schema(description = "账号状态")
    private Integer status;
    @Schema(description = "全局角色代码")
    private List<String> roles;
    @Schema(description = "注册时间")
    private LocalDateTime createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getAvatar() { return avatar; }
    public void setAvatar(String avatar) { this.avatar = avatar; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public List<String> getRoles() { return roles; }
    public void setRoles(List<String> roles) { this.roles = roles; }
    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
}
