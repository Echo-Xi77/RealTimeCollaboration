package com.example.collab.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@Schema(description = "用户通知")
public record NotificationVO(
        @Schema(description = "通知 ID") Long id,
        @Schema(description = "类型") String type,
        @Schema(description = "标题") String title,
        @Schema(description = "正文") String content,
        @Schema(description = "关联任务 ID") Long refId,
        @Schema(description = "1 已读，0 未读") Integer isRead,
        @Schema(description = "创建时间") LocalDateTime createTime) {
}
