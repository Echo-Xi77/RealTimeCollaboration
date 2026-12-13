package com.example.collab.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@Schema(description = "专注记录及倒计时")
public record FocusVO(
        @Schema(description = "专注记录 ID") Long id,
        @Schema(description = "用户 ID") Long userId,
        @Schema(description = "任务 ID") Long taskId,
        @Schema(description = "任务标题") String taskTitle,
        @Schema(description = "开始时间") LocalDateTime startTime,
        @Schema(description = "结束时间，进行中为空") LocalDateTime endTime,
        @Schema(description = "已记录秒数，进行中为空") Integer durationSec,
        @Schema(description = "1 完整完成，0 中断，进行中为空") Integer isCompleted,
        @Schema(description = "计划分钟数") int planMinutes,
        @Schema(description = "剩余分钟，向上取整") long remainMinutes) {
}
