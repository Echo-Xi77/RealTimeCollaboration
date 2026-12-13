package com.example.collab.event;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@Schema(description = "collab-events 主题事件")
public record CollabEvent(
        @Schema(description = "LOGIN、TASK_CREATED、TASK_ASSIGNED、TASK_STATUS_CHANGED、FOCUS_STARTED 或 FOCUS_ENDED") String eventType,
        @Schema(description = "操作用户 ID") Long userId,
        @Schema(description = "团队 ID，LOGIN 为空") Long teamId,
        @Schema(description = "任务、专注记录或登录用户 ID") Long refId,
        @Schema(description = "事件发生时间，Asia/Shanghai 本地时间") LocalDateTime occurredAt) {
}
