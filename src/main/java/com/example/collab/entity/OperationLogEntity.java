package com.example.collab.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;

@TableName("operation_log")
@Schema(description = "操作日志")
public class OperationLogEntity extends BaseEntity {

    @Schema(description = "操作用户 ID")
    private Long userId;

    @Schema(description = "事件类型")
    private String action;

    @Schema(description = "事件 JSON")
    private String detail;

    @Schema(description = "来源 IP，事件契约未携带时为空")
    private String ip;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }

    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }
}
