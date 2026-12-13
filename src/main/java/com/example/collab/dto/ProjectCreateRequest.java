package com.example.collab.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@Validated
@Schema(description = "创建项目请求")
public class ProjectCreateRequest {

    @NotNull
    @Positive
    @Schema(description = "所属团队 ID")
    private Long teamId;

    @NotBlank
    @Size(max = 100)
    @Schema(description = "项目名称")
    private String projectName;

    @Size(max = 500)
    @Schema(description = "项目描述")
    private String description;

    public Long getTeamId() { return teamId; }
    public void setTeamId(Long teamId) { this.teamId = teamId; }
    public String getProjectName() { return projectName; }
    public void setProjectName(String projectName) { this.projectName = projectName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
