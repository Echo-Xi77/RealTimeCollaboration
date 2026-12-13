package com.example.collab.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@Schema(description = "操作日志查询结果")
public record OperationLogVO(
        @Schema(description = "日志 ID") Long id,
        @Schema(description = "操作用户 ID") Long userId,
        @Schema(description = "操作类型") String action,
        @Schema(description = "事件 JSON") String detail,
        @Schema(description = "来源 IP，当前事件契约未提供时为空") String ip,
        @Schema(description = "日志写入时间") LocalDateTime createTime) {
}
