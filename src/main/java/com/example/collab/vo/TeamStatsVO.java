package com.example.collab.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;

@Schema(description = "团队统计")
public record TeamStatsVO(
        @Schema(description = "逐日完成趋势，含无完成任务的日期") List<DailyTrendVO> completionTrend,
        @Schema(description = "活动项目任务总数") long totalTasks,
        @Schema(description = "活动项目已完成任务数") long doneTasks,
        @Schema(description = "当前完成率，百分数 0 至 100") double completionRate,
        @Schema(description = "已过截止时间且未完成的任务数") long overdueTasks,
        @Schema(description = "当前成员被指派任务量") List<MemberTaskVO> memberTaskDistribution) {

    @Schema(description = "每日任务完成数")
    public record DailyTrendVO(@Schema(description = "日期") LocalDate date,
                               @Schema(description = "完成数") long taskDone) {
    }

    @Schema(description = "成员任务量")
    public record MemberTaskVO(@Schema(description = "用户 ID") Long userId,
                               @Schema(description = "昵称") String nickname,
                               @Schema(description = "被指派任务数") long total,
                               @Schema(description = "其中已完成数") long done) {
    }
}
