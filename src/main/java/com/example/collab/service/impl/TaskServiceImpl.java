package com.example.collab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.collab.common.BizException;
import com.example.collab.common.AfterCommit;
import com.example.collab.event.CollabEventPublisher;
import com.example.collab.common.PageVO;
import com.example.collab.dto.TaskRequest;
import com.example.collab.entity.NotificationEntity;
import com.example.collab.entity.ProjectEntity;
import com.example.collab.entity.TaskEntity;
import com.example.collab.entity.TeamMemberEntity;
import com.example.collab.mapper.NotificationMapper;
import com.example.collab.mapper.ProjectMapper;
import com.example.collab.mapper.StatDailyMapper;
import com.example.collab.mapper.TaskMapper;
import com.example.collab.mapper.TeamMapper;
import com.example.collab.mapper.TeamMemberMapper;
import com.example.collab.mapper.UserMapper;
import com.example.collab.service.TaskService;
import com.example.collab.vo.MyTaskVO;
import com.example.collab.vo.TaskVO;
import com.example.collab.websocket.WsMessage;
import com.example.collab.websocket.WsSessionManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class TaskServiceImpl implements TaskService {

    private final TaskMapper taskMapper;
    private final ProjectMapper projectMapper;
    private final StatDailyMapper statDailyMapper;
    private final TeamMapper teamMapper;
    private final TeamMemberMapper teamMemberMapper;
    private final NotificationMapper notificationMapper;
    private final UserMapper userMapper;
    private final WsSessionManager wsSessionManager;
    private final CollabEventPublisher events;

    public TaskServiceImpl(TaskMapper taskMapper, ProjectMapper projectMapper, StatDailyMapper statDailyMapper, TeamMapper teamMapper,
                           TeamMemberMapper teamMemberMapper, NotificationMapper notificationMapper,
                           UserMapper userMapper, WsSessionManager wsSessionManager, CollabEventPublisher events) {
        this.taskMapper = taskMapper;
        this.projectMapper = projectMapper;
        this.statDailyMapper = statDailyMapper;
        this.teamMapper = teamMapper;
        this.teamMemberMapper = teamMemberMapper;
        this.notificationMapper = notificationMapper;
        this.userMapper = userMapper;
        this.wsSessionManager = wsSessionManager;
        this.events = events;
    }

    @Override
    @Transactional
    public TaskVO create(Long userId, TaskRequest request) {
        ProjectEntity project = getActiveProject(request.getProjectId());
        requireManager(project.getTeamId(), userId);
        requireMembership(project.getTeamId(), request.getAssigneeId());

        TaskEntity task = new TaskEntity();
        copyRequest(request, task);
        task.setCreatorId(userId);
        task.setStatus("TODO");
        taskMapper.insert(task);
        writeNotification(task.getAssigneeId(), "TASK_ASSIGNED", "新任务指派", task.getTitle(), task.getId());
        AfterCommit.run(() -> sendAssignment(task));
        events.publish("TASK_CREATED", userId, project.getTeamId(), task.getId());
        events.publish("TASK_ASSIGNED", userId, project.getTeamId(), task.getId());
        return toVO(task);
    }

    @Override
    @Transactional
    public TaskVO update(Long userId, Long taskId, TaskRequest request) {
        TaskEntity task = getTask(taskId);
        ProjectEntity currentProject = getActiveProject(task.getProjectId());
        TeamMemberEntity operator = getMembership(currentProject.getTeamId(), userId);
        boolean manager = isManager(operator);
        if (!manager && !task.getAssigneeId().equals(userId)) {
            throw new BizException(403, "仅 OWNER、MANAGER 或被指派人可修改任务");
        }

        ProjectEntity requestedProject = getActiveProject(request.getProjectId());
        if (!requestedProject.getTeamId().equals(currentProject.getTeamId())) {
            throw new BizException(400, "任务不能移动到其他团队的项目");
        }
        requireMembership(requestedProject.getTeamId(), request.getAssigneeId());

        Long previousAssigneeId = task.getAssigneeId();
        copyRequest(request, task);
        taskMapper.updateById(task);
        if (!previousAssigneeId.equals(task.getAssigneeId())) {
            writeNotification(task.getAssigneeId(), "TASK_ASSIGNED", "任务指派已更新", task.getTitle(), task.getId());
            AfterCommit.run(() -> sendAssignment(task));
            events.publish("TASK_ASSIGNED", userId, currentProject.getTeamId(), task.getId());
        }
        return toVO(task);
    }

    @Override
    public PageVO<TaskVO> list(Long userId, Long projectId, Boolean mine, String status,
                               long pageNum, long pageSize) {
        ProjectEntity project = getActiveProject(projectId);
        requireMembership(project.getTeamId(), userId);
        if (status != null && !isTaskStatus(status)) {
            throw new BizException(400, "任务状态只能是 TODO、DOING 或 DONE");
        }
        LambdaQueryWrapper<TaskEntity> query = new LambdaQueryWrapper<TaskEntity>()
                .eq(TaskEntity::getProjectId, projectId)
                .eq(status != null, TaskEntity::getStatus, status)
                .eq(Boolean.TRUE.equals(mine), TaskEntity::getAssigneeId, userId)
                // create_time 只精确到秒，同一秒创建的任务要靠 id 定序，否则分页会出现重复或遗漏
                .orderByDesc(TaskEntity::getCreateTime)
                .orderByDesc(TaskEntity::getId);
        Page<TaskEntity> result = taskMapper.selectPage(new Page<>(pageNum, pageSize), query);
        return new PageVO<>(result.getRecords().stream().map(this::toVO).toList(), result.getTotal());
    }

    @Override
    public PageVO<MyTaskVO> mine(Long userId, String status, long pageNum, long pageSize) {
        if (status != null && !isTaskStatus(status)) {
            throw new BizException(400, "任务状态只能是 TODO、DOING 或 DONE");
        }
        Page<MyTaskVO> result = new Page<>(pageNum, pageSize);
        taskMapper.selectMine(result, userId, status);
        return new PageVO<>(result.getRecords(), result.getTotal());
    }

    @Override
    @Transactional
    public TaskVO updateStatus(Long userId, Long taskId, String status) {
        if (!isTaskStatus(status)) {
            throw new BizException(400, "任务状态只能是 TODO、DOING 或 DONE");
        }
        TaskEntity task = getTask(taskId);
        ProjectEntity project = getActiveProject(task.getProjectId());
        TeamMemberEntity operator = getMembership(project.getTeamId(), userId);
        boolean manager = isManager(operator);
        if (!manager && !task.getAssigneeId().equals(userId)) {
            throw new BizException(403, "仅被指派人或 OWNER、MANAGER 可修改任务状态");
        }
        if (!isAllowedTransition(task.getStatus(), status)) {
            throw new BizException(400, "不允许的任务状态流转");
        }
        task.setStatus(status);
        task.setDoneTime("DONE".equals(status) ? LocalDateTime.now() : null);
        taskMapper.updateById(task);
        if ("DONE".equals(status) && task.getDoneTime() != null) {
            statDailyMapper.refresh(project.getTeamId(), task.getAssigneeId(), task.getDoneTime().toLocalDate());
        }
        writeNotification(task.getAssigneeId(), "TASK_STATUS_CHANGED", "任务状态已更新", task.getTitle(), task.getId());
        AfterCommit.run(() -> sendStatusChange(userId, task));
        events.publish("TASK_STATUS_CHANGED", userId, project.getTeamId(), task.getId());
        return toVO(task);
    }

    private void copyRequest(TaskRequest request, TaskEntity task) {
        task.setProjectId(request.getProjectId());
        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
        task.setAssigneeId(request.getAssigneeId());
        task.setPriority(request.getPriority());
        task.setDueTime(request.getDueTime());
    }

    private ProjectEntity getActiveProject(Long projectId) {
        ProjectEntity project = projectMapper.selectById(projectId);
        if (project == null || project.getStatus() != 1) {
            throw new BizException(404, "进行中的项目不存在");
        }
        return project;
    }

    private TaskEntity getTask(Long taskId) {
        TaskEntity task = taskMapper.lockById(taskId);
        if (task == null) {
            throw new BizException(404, "任务不存在");
        }
        return task;
    }

    private void requireManager(Long teamId, Long userId) {
        if (teamMapper.selectById(teamId) == null) {
            throw new BizException(404, "团队不存在");
        }
        if (!isManager(getMembership(teamId, userId))) {
            throw new BizException(403, "仅 OWNER 或 MANAGER 可管理任务");
        }
    }

    private void requireMembership(Long teamId, Long userId) {
        getMembership(teamId, userId);
    }

    private TeamMemberEntity getMembership(Long teamId, Long userId) {
        TeamMemberEntity member = teamMemberMapper.selectOne(new LambdaQueryWrapper<TeamMemberEntity>()
                .eq(TeamMemberEntity::getTeamId, teamId)
                .eq(TeamMemberEntity::getUserId, userId));
        if (member == null) {
            throw new BizException(403, "不是该团队成员");
        }
        return member;
    }

    private boolean isManager(TeamMemberEntity member) {
        return "OWNER".equals(member.getLevel()) || "MANAGER".equals(member.getLevel());
    }

    private boolean isTaskStatus(String status) {
        return "TODO".equals(status) || "DOING".equals(status) || "DONE".equals(status);
    }

    private boolean isAllowedTransition(String current, String target) {
        return ("TODO".equals(current) && "DOING".equals(target))
                || ("DOING".equals(current) && ("TODO".equals(target) || "DONE".equals(target)));
    }

    private void writeNotification(Long userId, String type, String title, String taskTitle, Long taskId) {
        NotificationEntity notification = new NotificationEntity();
        notification.setUserId(userId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setContent(taskTitle);
        notification.setRefId(taskId);
        notification.setIsRead(0);
        notificationMapper.insert(notification);
    }

    private TaskVO toVO(TaskEntity task) {
        TaskVO result = new TaskVO();
        result.setId(task.getId());
        result.setProjectId(task.getProjectId());
        result.setTitle(task.getTitle());
        result.setDescription(task.getDescription());
        result.setAssigneeId(task.getAssigneeId());
        result.setCreatorId(task.getCreatorId());
        result.setStatus(task.getStatus());
        result.setPriority(task.getPriority());
        result.setDueTime(task.getDueTime());
        result.setDoneTime(task.getDoneTime());
        return result;
    }

    private void sendAssignment(TaskEntity task) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("taskId", task.getId());
        data.put("taskTitle", task.getTitle());
        data.put("dueTime", task.getDueTime());
        wsSessionManager.sendToUser(task.getAssigneeId(), new WsMessage("TASK_ASSIGNED", data));
    }

    private void sendStatusChange(Long operatorId, TaskEntity task) {
        String operatorName = userMapper.selectById(operatorId).getNickname();
        Map<String, Object> data = Map.of(
                "taskId", task.getId(),
                "status", task.getStatus(),
                "operatorName", operatorName == null ? "" : operatorName);
        WsMessage message = new WsMessage("TASK_STATUS_CHANGED", data);
        wsSessionManager.sendToUser(task.getAssigneeId(), message);
        if (!task.getCreatorId().equals(task.getAssigneeId())) {
            wsSessionManager.sendToUser(task.getCreatorId(), message);
        }
    }
}
