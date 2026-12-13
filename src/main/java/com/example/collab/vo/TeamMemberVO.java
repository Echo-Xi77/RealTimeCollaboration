package com.example.collab.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "团队成员信息")
public class TeamMemberVO {

    @Schema(description = "用户 ID")
    private Long userId;
    @Schema(description = "登录名")
    private String username;
    @Schema(description = "显示名称")
    private String nickname;
    @Schema(description = "团队职务")
    private String level;
    @Schema(description = "加入时间")
    private LocalDateTime joinTime;
    @Schema(description = "当前在线状态")
    private boolean online;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }
    public LocalDateTime getJoinTime() { return joinTime; }
    public void setJoinTime(LocalDateTime joinTime) { this.joinTime = joinTime; }
    public boolean isOnline() { return online; }
    public void setOnline(boolean online) { this.online = online; }
}
