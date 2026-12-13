package com.example.collab.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;

@TableName("user")
@Schema(description = "系统用户")
public class UserEntity extends BaseEntity {

    @Schema(description = "登录名", example = "alice")
    private String username;

    @Schema(description = "BCrypt 密码哈希", accessMode = Schema.AccessMode.WRITE_ONLY)
    private String password;

    @Schema(description = "显示名称", example = "Alice")
    private String nickname;

    @Schema(description = "头像地址")
    private String avatar;

    @Schema(description = "账号状态，1正常，0禁用", example = "1")
    private Integer status;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getAvatar() { return avatar; }
    public void setAvatar(String avatar) { this.avatar = avatar; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
