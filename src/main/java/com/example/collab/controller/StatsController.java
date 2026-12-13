package com.example.collab.controller;

import com.example.collab.common.Result;
import com.example.collab.security.UserContext;
import com.example.collab.service.StatsService;
import com.example.collab.vo.LeaderboardVO;
import com.example.collab.vo.OnlineMemberVO;
import com.example.collab.vo.TeamStatsVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@Validated
@RestController
@RequestMapping("/api/stats")
@Tag(name = "统计")
public class StatsController {

    private final StatsService service;

    public StatsController(StatsService service) {
        this.service = service;
    }

    @GetMapping("/team")
    @Operation(summary = "团队完成趋势、完成率、超期任务与成员任务量")
    public Result<TeamStatsVO> team(@RequestParam @Positive Long teamId,
            @Parameter(description = "开始日期 yyyy-MM-dd，默认最近 7 天")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @Parameter(description = "结束日期 yyyy-MM-dd，默认今天")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo) {
        return Result.success(service.team(UserContext.requireUserId(), teamId, dateFrom, dateTo));
    }

    @GetMapping("/leaderboard")
    @Operation(summary = "项目专注时长排行")
    public Result<List<LeaderboardVO>> leaderboard(@RequestParam @Positive Long projectId) {
        return Result.success(service.leaderboard(UserContext.requireUserId(), projectId));
    }

    @GetMapping("/online")
    @Operation(summary = "团队在线成员与本团队专注剩余分钟")
    public Result<List<OnlineMemberVO>> online(@RequestParam @Positive Long teamId) {
        return Result.success(service.online(UserContext.requireUserId(), teamId));
    }
}
