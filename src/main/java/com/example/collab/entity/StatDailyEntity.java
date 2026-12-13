package com.example.collab.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@TableName("stat_daily")
@Schema(description = "按日统计")
public class StatDailyEntity extends BaseEntity {

    @Schema(description = "团队 ID")
    private Long teamId;

    @Schema(description = "用户 ID")
    private Long userId;

    @Schema(description = "统计日期")
    private LocalDate statDate;

    @Schema(description = "完成任务数")
    private Integer taskDone;

    @Schema(description = "创建任务数")
    private Integer taskCreated;

    @Schema(description = "专注秒数")
    private Integer focusSec;

    public Long getTeamId() { return teamId; }
    public void setTeamId(Long teamId) { this.teamId = teamId; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public LocalDate getStatDate() { return statDate; }
    public void setStatDate(LocalDate statDate) { this.statDate = statDate; }

    public Integer getTaskDone() { return taskDone; }
    public void setTaskDone(Integer taskDone) { this.taskDone = taskDone; }

    public Integer getTaskCreated() { return taskCreated; }
    public void setTaskCreated(Integer taskCreated) { this.taskCreated = taskCreated; }

    public Integer getFocusSec() { return focusSec; }
    public void setFocusSec(Integer focusSec) { this.focusSec = focusSec; }
}
