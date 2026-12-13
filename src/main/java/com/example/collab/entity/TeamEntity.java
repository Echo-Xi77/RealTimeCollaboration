package com.example.collab.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;

@TableName("team")
@Schema(description = "团队")
public class TeamEntity extends BaseEntity {

    @Schema(description = "团队名称")
    private String teamName;

    @Schema(description = "团队所有者用户 ID")
    private Long ownerId;

    @Schema(description = "六位邀请码")
    private String inviteCode;

    public String getTeamName() {
        return teamName;
    }

    public void setTeamName(String teamName) {
        this.teamName = teamName;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

    public String getInviteCode() {
        return inviteCode;
    }

    public void setInviteCode(String inviteCode) {
        this.inviteCode = inviteCode;
    }
}
