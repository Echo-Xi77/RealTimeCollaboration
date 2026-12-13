package com.example.collab.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;

@Validated
@Schema(description = "结束专注请求")
public record FocusFinishRequest(
        @NotNull @Positive @Schema(description = "专注记录 ID") Long focusId,
        @NotNull @Min(0) @Max(1) @Schema(description = "1 完整完成，0 手动中断") Integer isCompleted) {
}
