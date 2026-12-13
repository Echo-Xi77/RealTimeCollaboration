package com.example.collab.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;

@Validated
@Schema(description = "开始专注请求")
public record FocusStartRequest(
        @NotNull @Positive @Schema(description = "指派给自己的任务 ID") Long taskId,
        @NotNull @Positive @Max(1440) @Schema(description = "计划分钟数，1 至 1440") Integer planMinutes) {
}
