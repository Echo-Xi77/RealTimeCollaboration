package com.example.collab.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import io.swagger.v3.oas.annotations.media.Schema;

@TableName("project")
@Schema(description = "团队项目")
public class ProjectEntity extends BaseEntity {

    @Schema(description = "项目名称")
    private String projectName;

    @Schema(description = "所属团队 ID")
    private Long teamId;

    @Schema(description = "项目描述")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String description;

    @Schema(description = "项目状态，1进行中，0归档")
    private Integer status;

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public Long getTeamId() {
        return teamId;
    }

    public void setTeamId(Long teamId) {
        this.teamId = teamId;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }
}
