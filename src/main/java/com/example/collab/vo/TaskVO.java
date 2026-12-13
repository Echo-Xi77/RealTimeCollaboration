package com.example.collab.vo;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "任务信息")
public class TaskVO {

    @Schema(description = "任务 ID")
    private Long id;
    @Schema(description = "项目 ID")
    private Long projectId;
    @Schema(description = "任务标题")
    private String title;
    @Schema(description = "任务描述")
    private String description;
    @Schema(description = "被指派用户 ID")
    private Long assigneeId;
    @Schema(description = "创建用户 ID")
    private Long creatorId;
    @Schema(description = "任务状态")
    private String status;
    @Schema(description = "优先级")
    private Integer priority;
    @Schema(description = "截止时间")
    private LocalDateTime dueTime;
    @Schema(description = "完成时间")
    private LocalDateTime doneTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Long getAssigneeId() { return assigneeId; }
    public void setAssigneeId(Long assigneeId) { this.assigneeId = assigneeId; }
    public Long getCreatorId() { return creatorId; }
    public void setCreatorId(Long creatorId) { this.creatorId = creatorId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }
    public LocalDateTime getDueTime() { return dueTime; }
    public void setDueTime(LocalDateTime dueTime) { this.dueTime = dueTime; }
    public LocalDateTime getDoneTime() { return doneTime; }
    public void setDoneTime(LocalDateTime doneTime) { this.doneTime = doneTime; }
}
