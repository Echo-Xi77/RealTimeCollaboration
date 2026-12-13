package com.example.collab.vo;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "项目及任务统计")
public class ProjectVO {

    @Schema(description = "项目 ID")
    private Long id;
    @Schema(description = "团队 ID")
    private Long teamId;
    @Schema(description = "项目名称")
    private String projectName;
    @Schema(description = "项目描述")
    private String description;
    @Schema(description = "项目状态")
    private Integer status;
    @Schema(description = "任务总数")
    private long total;
    @Schema(description = "已完成任务数")
    private long done;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTeamId() { return teamId; }
    public void setTeamId(Long teamId) { this.teamId = teamId; }
    public String getProjectName() { return projectName; }
    public void setProjectName(String projectName) { this.projectName = projectName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public long getTotal() { return total; }
    public void setTotal(long total) { this.total = total; }
    public long getDone() { return done; }
    public void setDone(long done) { this.done = done; }
}
