package com.example.collab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.collab.common.BizException;
import com.example.collab.entity.ProjectEntity;
import com.example.collab.entity.TeamMemberEntity;
import com.example.collab.mapper.ProjectMapper;
import com.example.collab.mapper.StatsMapper;
import com.example.collab.mapper.TaskMapper;
import com.example.collab.mapper.TeamMapper;
import com.example.collab.mapper.TeamMemberMapper;
import com.example.collab.service.FocusService;
import com.example.collab.service.StatsService;
import com.example.collab.vo.FocusVO;
import com.example.collab.vo.LeaderboardVO;
import com.example.collab.vo.OnlineMemberVO;
import com.example.collab.vo.TeamMemberVO;
import com.example.collab.vo.TeamStatsVO;
import com.example.collab.vo.TeamStatsVO.DailyTrendVO;
import com.example.collab.websocket.WsSessionManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class StatsServiceImpl implements StatsService {

    private final StatsMapper stats;
    private final TeamMapper teams;
    private final TeamMemberMapper members;
    private final ProjectMapper projects;
    private final TaskMapper tasks;
    private final FocusService focusService;
    private final WsSessionManager sessions;

    public StatsServiceImpl(StatsMapper stats, TeamMapper teams, TeamMemberMapper members,
                            ProjectMapper projects, TaskMapper tasks, FocusService focusService,
                            WsSessionManager sessions) {
        this.stats = stats;
        this.teams = teams;
        this.members = members;
        this.projects = projects;
        this.tasks = tasks;
        this.focusService = focusService;
        this.sessions = sessions;
    }

    @Override
    @Transactional(readOnly = true)
    public TeamStatsVO team(Long userId, Long teamId, LocalDate dateFrom, LocalDate dateTo) {
        requireMember(userId, teamId);
        LocalDate to = dateTo == null ? LocalDate.now() : dateTo;
        LocalDate from = dateFrom == null ? to.minusDays(6) : dateFrom;
        if (from.isAfter(to)) {
            throw new BizException(400, "开始日期不能晚于结束日期");
        }
        Map<LocalDate, DailyTrendVO> recorded = stats.trend(teamId, from, to).stream()
                .collect(Collectors.toMap(DailyTrendVO::date, Function.identity()));
        List<DailyTrendVO> trend = new ArrayList<>();
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            trend.add(recorded.getOrDefault(date, new DailyTrendVO(date, 0)));
        }
        long total = stats.total(teamId);
        long done = stats.done(teamId);
        double rate = total == 0 ? 0 : Math.round(done * 10000.0 / total) / 100.0;
        return new TeamStatsVO(trend, total, done, rate, stats.overdue(teamId), stats.distribution(teamId));
    }

    @Override
    public List<LeaderboardVO> leaderboard(Long userId, Long projectId) {
        ProjectEntity project = projects.selectById(projectId);
        if (project == null) {
            throw new BizException(404, "项目不存在");
        }
        requireMember(userId, project.getTeamId());
        return stats.leaderboard(projectId);
    }

    @Override
    public List<OnlineMemberVO> online(Long userId, Long teamId) {
        requireMember(userId, teamId);
        List<OnlineMemberVO> result = new ArrayList<>();
        for (TeamMemberVO member : members.selectMembers(teamId)) {
            if (sessions.isOnline(member.getUserId())) {
                FocusVO focus = focusService.my(member.getUserId()).ongoing();
                boolean belongsToTeam = focus != null && teamId.equals(tasks.teamIdForTask(focus.taskId()));
                result.add(new OnlineMemberVO(member.getUserId(), member.getNickname(), member.getLevel(), true,
                        belongsToTeam ? focus.taskTitle() : null, belongsToTeam ? focus.remainMinutes() : 0));
            }
        }
        return result;
    }

    private void requireMember(Long userId, Long teamId) {
        if (teams.selectById(teamId) == null) {
            throw new BizException(404, "团队不存在");
        }
        if (members.selectCount(new LambdaQueryWrapper<TeamMemberEntity>()
                .eq(TeamMemberEntity::getTeamId, teamId).eq(TeamMemberEntity::getUserId, userId)) == 0) {
            throw new BizException(403, "不是该团队成员");
        }
    }
}
