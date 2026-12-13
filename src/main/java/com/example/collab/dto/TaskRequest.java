package com.example.collab.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

@Validated
@Schema(description = "创建或更新任务请求")
public class TaskRequest {

    @NotNull
    @Positive
    @Schema(description = "项目 ID")
    private Long projectId;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "任务标题")
    private String title;

    @Size(max = 1000)
    @Schema(description = "任务描述")
    private String description;

    @NotNull
    @Positive
    @Schema(description = "被指派用户 ID")
    private Long assigneeId;

    @NotNull
    @Positive
    @Max(3)
    @Schema(description = "优先级，1低，2中，3高", example = "2")
    private Integer priority;

    @Schema(description = "截止时间，ISO 本地日期时间")
    private LocalDateTime dueTime;

    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Long getAssigneeId() { return assigneeId; }
    public void setAssigneeId(Long assigneeId) { this.assigneeId = assigneeId; }
    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }
    public LocalDateTime getDueTime() { return dueTime; }
    public void setDueTime(LocalDateTime dueTime) { this.dueTime = dueTime; }
}
