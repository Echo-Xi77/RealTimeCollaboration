package com.example.collab.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;

@TableName("notification")
@Schema(description = "用户通知")
public class NotificationEntity extends BaseEntity {

    @Schema(description = "接收通知的用户 ID")
    private Long userId;
    @Schema(description = "通知类型")
    private String type;
    @Schema(description = "通知标题")
    private String title;
    @Schema(description = "通知正文")
    private String content;
    @Schema(description = "关联任务 ID")
    private Long refId;
    @Schema(description = "是否已读")
    private Integer isRead;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public Long getRefId() { return refId; }
    public void setRefId(Long refId) { this.refId = refId; }
    public Integer getIsRead() { return isRead; }
    public void setIsRead(Integer isRead) { this.isRead = isRead; }
}
