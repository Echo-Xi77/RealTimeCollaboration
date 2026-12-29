package com.example.collab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.collab.common.BizException;
import com.example.collab.dto.ProjectCreateRequest;
import com.example.collab.dto.ProjectUpdateRequest;
import com.example.collab.entity.ProjectEntity;
import com.example.collab.entity.TeamMemberEntity;
import com.example.collab.mapper.ProjectMapper;
import com.example.collab.mapper.TaskMapper;
import com.example.collab.mapper.TeamMapper;
import com.example.collab.mapper.TeamMemberMapper;
import com.example.collab.service.ProjectService;
import com.example.collab.vo.ProjectVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectMapper projectMapper;
    private final TeamMapper teamMapper;
    private final TeamMemberMapper teamMemberMapper;
    private final TaskMapper taskMapper;

    public ProjectServiceImpl(ProjectMapper projectMapper, TeamMapper teamMapper,
                              TeamMemberMapper teamMemberMapper, TaskMapper taskMapper) {
        this.projectMapper = projectMapper;
        this.teamMapper = teamMapper;
        this.teamMemberMapper = teamMemberMapper;
        this.taskMapper = taskMapper;
    }

    @Override
    @Transactional
    public ProjectVO create(Long userId, ProjectCreateRequest request) {
        requireManager(request.getTeamId(), userId);
        ProjectEntity project = new ProjectEntity();
        project.setTeamId(request.getTeamId());
        project.setProjectName(request.getProjectName());
        project.setDescription(request.getDescription());
        project.setStatus(1);
        projectMapper.insert(project);
        return toProjectVO(project);
    }

    @Override
    public List<ProjectVO> list(Long userId, Long teamId) {
        requireMembership(teamId, userId);
        return projectMapper.selectList(new LambdaQueryWrapper<ProjectEntity>()
                        .eq(ProjectEntity::getTeamId, teamId)
                        .eq(ProjectEntity::getStatus, 1)
                        .orderByDesc(ProjectEntity::getCreateTime)
                        .orderByDesc(ProjectEntity::getId)).stream()
                .map(this::toProjectVO)
                .toList();
    }

    @Override
    public ProjectVO get(Long userId, Long projectId) {
        ProjectEntity project = getProject(projectId);
        if (project.getStatus() == null || project.getStatus() != 1) {
            throw new BizException(404, "项目不存在");
        }
        requireMembership(project.getTeamId(), userId);
        return toProjectVO(project);
    }

    @Override
    @Transactional
    public ProjectVO update(Long userId, Long projectId, ProjectUpdateRequest request) {
        ProjectEntity project = getProject(projectId);
        requireManager(project.getTeamId(), userId);
        project.setProjectName(request.getProjectName());
        project.setDescription(request.getDescription());
        projectMapper.updateById(project);
        return toProjectVO(project);
    }

    @Override
    @Transactional
    public void archive(Long userId, Long projectId) {
        ProjectEntity project = getProject(projectId);
        requireManager(project.getTeamId(), userId);
        project.setStatus(0);
        projectMapper.updateById(project);
        projectMapper.deleteById(projectId);
    }

    private ProjectEntity getProject(Long projectId) {
        ProjectEntity project = projectMapper.selectById(projectId);
        if (project == null) {
            throw new BizException(404, "项目不存在");
        }
        return project;
    }

    private void requireMembership(Long teamId, Long userId) {
        if (teamMapper.selectById(teamId) == null) {
            throw new BizException(404, "团队不存在");
        }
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

    private void requireManager(Long teamId, Long userId) {
        if (teamMapper.selectById(teamId) == null) {
            throw new BizException(404, "团队不存在");
        }
        TeamMemberEntity member = getMembership(teamId, userId);
        if (!"OWNER".equals(member.getLevel()) && !"MANAGER".equals(member.getLevel())) {
            throw new BizException(403, "仅 OWNER 或 MANAGER 可管理项目");
        }
    }

    private ProjectVO toProjectVO(ProjectEntity project) {
        ProjectVO result = new ProjectVO();
        result.setId(project.getId());
        result.setTeamId(project.getTeamId());
        result.setProjectName(project.getProjectName());
        result.setDescription(project.getDescription());
        result.setStatus(project.getStatus());
        result.setTotal(taskMapper.countByProjectId(project.getId()));
        result.setDone(taskMapper.countDoneByProjectId(project.getId()));
        return result;
    }
}
