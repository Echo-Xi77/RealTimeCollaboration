package com.example.collab.vo;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "我的任务：任务信息加所属项目与团队")
public class MyTaskVO extends TaskVO {

    @Schema(description = "项目名称")
    private String projectName;
    @Schema(description = "团队 ID")
    private Long teamId;
    @Schema(description = "团队名称")
    private String teamName;

    public String getProjectName() { return projectName; }
    public void setProjectName(String projectName) { this.projectName = projectName; }
    public Long getTeamId() { return teamId; }
    public void setTeamId(Long teamId) { this.teamId = teamId; }
    public String getTeamName() { return teamName; }
    public void setTeamName(String teamName) { this.teamName = teamName; }
}
