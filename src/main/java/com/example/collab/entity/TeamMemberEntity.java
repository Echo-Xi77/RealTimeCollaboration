package com.example.collab.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@TableName("team_member")
@Schema(description = "团队成员关系")
public class TeamMemberEntity extends BaseEntity {

    @Schema(description = "团队 ID")
    private Long teamId;

    @Schema(description = "用户 ID")
    private Long userId;

    @Schema(description = "团队职务，OWNER、MANAGER 或 MEMBER")
    private String level;

    @Schema(description = "加入时间")
    private LocalDateTime joinTime;

    public Long getTeamId() {
        return teamId;
    }

    public void setTeamId(Long teamId) {
        this.teamId = teamId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }

    public LocalDateTime getJoinTime() {
        return joinTime;
    }

    public void setJoinTime(LocalDateTime joinTime) {
        this.joinTime = joinTime;
    }
}
