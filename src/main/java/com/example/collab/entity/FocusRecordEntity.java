package com.example.collab.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@TableName("focus_record")
@Schema(description = "专注记录")
public class FocusRecordEntity extends BaseEntity {

    @Schema(description = "用户 ID")
    private Long userId;

    @Schema(description = "任务 ID")
    private Long taskId;

    @Schema(description = "开始时间")
    private LocalDateTime startTime;

    @Schema(description = "结束时间")
    private LocalDateTime endTime;

    @Schema(description = "实际专注秒数")
    private Integer durationSec;

    private Integer planMinutes;

    public Integer getPlanMinutes() { return planMinutes; }
    public void setPlanMinutes(Integer planMinutes) { this.planMinutes = planMinutes; }

    @Schema(description = "1 完成，0 中断，进行中为空")
    private Integer isCompleted;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }

    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

    public LocalDateTime getEndTime() { return endTime; }
    public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }

    public Integer getDurationSec() { return durationSec; }
    public void setDurationSec(Integer durationSec) { this.durationSec = durationSec; }

    public Integer getIsCompleted() { return isCompleted; }
    public void setIsCompleted(Integer isCompleted) { this.isCompleted = isCompleted; }
}
