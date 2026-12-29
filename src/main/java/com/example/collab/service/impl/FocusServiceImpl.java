package com.example.collab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.collab.common.AfterCommit;
import com.example.collab.common.BizException;
import com.example.collab.dto.FocusFinishRequest;
import com.example.collab.dto.FocusStartRequest;
import com.example.collab.event.CollabEventPublisher;
import com.example.collab.entity.FocusRecordEntity;
import com.example.collab.entity.ProjectEntity;
import com.example.collab.entity.TaskEntity;
import com.example.collab.entity.TeamMemberEntity;
import com.example.collab.entity.UserEntity;
import com.example.collab.mapper.FocusRecordMapper;
import com.example.collab.mapper.ProjectMapper;
import com.example.collab.mapper.TaskMapper;
import com.example.collab.mapper.TeamMemberMapper;
import com.example.collab.mapper.UserMapper;
import com.example.collab.service.FocusService;
import com.example.collab.vo.FocusMyVO;
import com.example.collab.vo.FocusVO;
import com.example.collab.websocket.WsMessage;
import com.example.collab.websocket.WsSessionManager;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import com.example.collab.vo.FocusProgress;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Service
public class FocusServiceImpl implements FocusService {

    private static final Logger LOG = LoggerFactory.getLogger(FocusServiceImpl.class);
    private final FocusRecordMapper focusMapper;
    private final TaskMapper taskMapper;
    private final ProjectMapper projectMapper;
    private final TeamMemberMapper memberMapper;
    private final UserMapper userMapper;
    private final WsSessionManager sessions;
    private final ScheduledExecutorService scheduler;
    private final CollabEventPublisher events;

    public FocusServiceImpl(FocusRecordMapper focusMapper, TaskMapper taskMapper,
                            ProjectMapper projectMapper, TeamMemberMapper memberMapper,
                            UserMapper userMapper, WsSessionManager sessions,
                            ScheduledExecutorService scheduler, CollabEventPublisher events) {
        this.focusMapper = focusMapper;
        this.taskMapper = taskMapper;
        this.projectMapper = projectMapper;
        this.memberMapper = memberMapper;
        this.userMapper = userMapper;
        this.sessions = sessions;
        this.scheduler = scheduler;
        this.events = events;
    }

    @PostConstruct
    public void scheduleBroadcasts() {
        scheduler.scheduleAtFixedRate(this::broadcastOngoing, 60, 60, TimeUnit.SECONDS);
    }

    @Override
    @Transactional
    public FocusVO start(Long userId, FocusStartRequest request) {
        UserEntity user = userMapper.lockById(userId);
        if (user == null) {
            throw new BizException(401, "用户不存在");
        }
        if (findOngoing(userId) != null) {
            throw new BizException(400, "已有进行中的专注");
        }
        TaskEntity task = taskMapper.selectById(request.taskId());
        if (task == null) {
            throw new BizException(404, "任务不存在");
        }
        ProjectEntity project = projectMapper.selectById(task.getProjectId());
        if (project == null || project.getStatus() != 1) {
            throw new BizException(404, "活动项目不存在");
        }
        if (!task.getAssigneeId().equals(userId) || memberMapper.selectCount(
                new LambdaQueryWrapper<TeamMemberEntity>().eq(TeamMemberEntity::getTeamId, project.getTeamId())
                        .eq(TeamMemberEntity::getUserId, userId)) == 0) {
            throw new BizException(403, "只能在本团队指派给自己的任务上专注");
        }
        if ("DONE".equals(task.getStatus())) {
            throw new BizException(400, "已完成任务不能开始专注");
        }
        FocusRecordEntity focus = new FocusRecordEntity();
        focus.setUserId(userId);
        focus.setTaskId(task.getId());
        focus.setStartTime(LocalDateTime.now());
        focus.setPlanMinutes(request.planMinutes());
        focusMapper.insert(focus);
        events.publish("FOCUS_STARTED", userId, project.getTeamId(), focus.getId());
        AfterCommit.run(() -> {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("focusId", focus.getId());
            data.put("teamId", project.getTeamId());
            data.put("userId", userId);
            data.put("nickname", user.getNickname());
            data.put("taskId", task.getId());
            data.put("taskTitle", task.getTitle());
            data.put("planMinutes", request.planMinutes());
            data.put("startTime", focus.getStartTime());
            sessions.broadcastToTeam(project.getTeamId(), new WsMessage("FOCUS_STARTED", data));
        });
        return toVO(focus, request.planMinutes());
    }

    @Override
    @Transactional
    public FocusVO finish(Long userId, FocusFinishRequest request) {
        userMapper.lockById(userId);
        FocusRecordEntity focus = focusMapper.selectById(request.focusId());
        if (focus == null) {
            throw new BizException(404, "专注记录不存在");
        }
        if (!focus.getUserId().equals(userId)) {
            throw new BizException(403, "只能结束自己的专注");
        }
        int plan = planMinutes(focus);
        if (focus.getEndTime() != null) {
            return toVO(focus, plan);
        }
        focus.setPlanMinutes(plan);
        focus.setEndTime(LocalDateTime.now());
        focus.setDurationSec((int) Math.min(Integer.MAX_VALUE,
                Math.max(0, Duration.between(focus.getStartTime(), focus.getEndTime()).getSeconds())));
        focus.setIsCompleted(request.isCompleted());
        focusMapper.updateById(focus);
        Long teamId = taskMapper.teamIdForTask(focus.getTaskId());
        events.publish("FOCUS_ENDED", userId, teamId, focus.getId());
        AfterCommit.run(() -> {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("focusId", focus.getId());
            data.put("teamId", teamId);
            data.put("userId", userId);
            data.put("durationSec", focus.getDurationSec());
            data.put("isCompleted", focus.getIsCompleted());
            sessions.broadcastToTeam(teamId, new WsMessage("FOCUS_ENDED", data));
        });
        return toVO(focus, plan);
    }

    @Override
    public FocusMyVO my(Long userId) {
        return new FocusMyVO(ongoing(userId), focusMapper.todaySeconds(userId),
                FocusProgress.fromSeconds(focusMapper.earnedSeconds(userId)));
    }

    @Override
    public FocusVO ongoing(Long userId) {
        FocusRecordEntity focus = findOngoing(userId);
        return focus == null ? null : toVO(focus, planMinutes(focus));
    }

    private int planMinutes(FocusRecordEntity focus) {
        return focus.getPlanMinutes() == null ? 25 : focus.getPlanMinutes();
    }

    private FocusRecordEntity findOngoing(Long userId) {
        return focusMapper.selectOne(new LambdaQueryWrapper<FocusRecordEntity>()
                .eq(FocusRecordEntity::getUserId, userId).isNull(FocusRecordEntity::getEndTime)
                .orderByDesc(FocusRecordEntity::getId).last("LIMIT 1"));
    }

    private FocusVO toVO(FocusRecordEntity focus, int plan) {
        TaskEntity task = taskMapper.selectById(focus.getTaskId());
        return new FocusVO(focus.getId(), focus.getUserId(), focus.getTaskId(),
                task == null ? "" : task.getTitle(), focus.getStartTime(), focus.getEndTime(),
                focus.getDurationSec(), focus.getIsCompleted(), plan, remaining(focus, plan));
    }

    private long remaining(FocusRecordEntity focus, int plan) {
        if (focus.getEndTime() != null) {
            return 0;
        }
        long seconds = Duration.between(LocalDateTime.now(), focus.getStartTime().plusMinutes(plan)).getSeconds();
        return Math.max(0, (seconds + 59) / 60);
    }

    private void broadcastOngoing() {
        try {
            for (FocusRecordEntity focus : focusMapper.selectList(new LambdaQueryWrapper<FocusRecordEntity>()
                    .isNull(FocusRecordEntity::getEndTime))) {
                Long teamId = taskMapper.teamIdForTask(focus.getTaskId());
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("focusId", focus.getId());
                data.put("teamId", teamId);
                data.put("userId", focus.getUserId());
                data.put("remainMinutes", remaining(focus, planMinutes(focus)));
                sessions.broadcastToTeam(teamId, new WsMessage("FOCUS_UPDATED", data));
            }
        } catch (RuntimeException exception) {
            LOG.warn("专注定时广播失败，下分钟重试", exception);
        }
    }
}
