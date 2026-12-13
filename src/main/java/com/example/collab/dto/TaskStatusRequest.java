package com.example.collab.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@Validated
@Schema(description = "更新任务状态请求")
public class TaskStatusRequest {

    @NotBlank
    @Pattern(regexp = "TODO|DOING|DONE")
    @Schema(description = "目标任务状态", example = "DOING")
    private String status;

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
