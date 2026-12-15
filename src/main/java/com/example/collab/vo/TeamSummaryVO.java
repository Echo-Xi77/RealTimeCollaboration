package com.example.collab.vo;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "我的团队摘要")
public class TeamSummaryVO {

    @Schema(description = "团队 ID")
    private Long id;
    @Schema(description = "团队名称")
    private String teamName;
    @Schema(description = "所有者用户 ID")
    private Long ownerId;
    @Schema(description = "当前用户团队职务")
    private String level;
    @Schema(description = "邀请码，仅当前用户是该团队 OWNER 时返回，其他职务为空")
    private String inviteCode;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTeamName() { return teamName; }
    public void setTeamName(String teamName) { this.teamName = teamName; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }
    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }
    public String getInviteCode() { return inviteCode; }
    public void setInviteCode(String inviteCode) { this.inviteCode = inviteCode; }
}
