package com.example.collab.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Validated
@Schema(description = "用户状态更新请求")
public class UserStatusRequest {

    @NotNull
    @Min(0)
    @Max(1)
    @Schema(description = "1启用，0禁用", example = "1")
    private Integer status;

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
