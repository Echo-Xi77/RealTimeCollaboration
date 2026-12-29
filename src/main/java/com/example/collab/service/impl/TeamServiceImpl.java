package com.example.collab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.collab.common.BizException;
import com.example.collab.dto.JoinTeamRequest;
import com.example.collab.dto.MemberLevelRequest;
import com.example.collab.dto.TeamCreateRequest;
import com.example.collab.dto.TeamTransferRequest;
import com.example.collab.dto.TeamUpdateRequest;
import com.example.collab.entity.TeamEntity;
import com.example.collab.entity.TeamMemberEntity;
import com.example.collab.mapper.ChatConversationMapper;
import com.example.collab.mapper.TeamMapper;
import com.example.collab.mapper.TeamMemberMapper;
import com.example.collab.service.TeamService;
import com.example.collab.vo.TeamMemberVO;
import com.example.collab.vo.TeamSummaryVO;
import com.example.collab.vo.TeamVO;
import com.example.collab.websocket.WsSessionManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class TeamServiceImpl implements TeamService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final ChatConversationMapper chats;
    private final TeamMapper teamMapper;
    private final TeamMemberMapper teamMemberMapper;
    private final WsSessionManager wsSessionManager;

    public TeamServiceImpl(TeamMapper teamMapper, TeamMemberMapper teamMemberMapper,
                           WsSessionManager wsSessionManager, ChatConversationMapper chats) {
        this.chats = chats;
        this.teamMapper = teamMapper;
        this.teamMemberMapper = teamMemberMapper;
        this.wsSessionManager = wsSessionManager;
    }

    @Override
    @Transactional
    public TeamVO create(Long userId, TeamCreateRequest request) {
        TeamEntity team = new TeamEntity();
        team.setTeamName(request.getTeamName());
        team.setOwnerId(userId);
        team.setInviteCode(generateUniqueInviteCode());
        teamMapper.insert(team);

        TeamMemberEntity owner = new TeamMemberEntity();
        owner.setTeamId(team.getId());
        owner.setUserId(userId);
        owner.setLevel("OWNER");
        owner.setJoinTime(LocalDateTime.now());
        teamMemberMapper.insert(owner);
        return toTeamVO(team, "OWNER", true);
    }

    @Override
    public List<TeamSummaryVO> myTeams(Long userId) {
        return teamMemberMapper.selectTeamsForUser(userId);
    }

    @Override
    @Transactional
    public TeamVO update(Long userId, Long teamId, TeamUpdateRequest request) {
        requireOwner(teamId, userId);
        TeamEntity team = getTeam(teamId);
        team.setTeamName(request.getTeamName());
        teamMapper.updateById(team);
        return toTeamVO(team, "OWNER", false);
    }

    @Override
    @Transactional
    public TeamVO regenerateInviteCode(Long userId, Long teamId) {
        requireOwner(teamId, userId);
        TeamEntity team = getTeam(teamId);
        team.setInviteCode(generateUniqueInviteCode());
        teamMapper.updateById(team);
        return toTeamVO(team, "OWNER", true);
    }

    @Override
    @Transactional
    public TeamVO join(Long userId, JoinTeamRequest request) {
        TeamEntity team = teamMapper.selectOne(new LambdaQueryWrapper<TeamEntity>()
                .eq(TeamEntity::getInviteCode, request.getInviteCode()));
        if (team == null) {
            throw new BizException(404, "邀请码不存在");
        }

        teamMapper.lockById(team.getId());
        TeamMemberEntity existing = teamMemberMapper.selectIncludingDeleted(team.getId(), userId);
        if (existing == null) {
            TeamMemberEntity member = new TeamMemberEntity();
            member.setTeamId(team.getId());
            member.setUserId(userId);
            member.setLevel("MEMBER");
            member.setJoinTime(LocalDateTime.now());
            teamMemberMapper.insert(member);
        } else if (existing.getDeleted() != null && existing.getDeleted() == 1) {
            teamMemberMapper.restore(team.getId(), userId, "MEMBER");
        }
        return toTeamVO(team, existing != null && existing.getDeleted() == 0
                ? existing.getLevel() : "MEMBER", false);
    }

    @Override
    public List<TeamMemberVO> members(Long userId, Long teamId) {
        getMembership(teamId, userId);
        List<TeamMemberVO> members = teamMemberMapper.selectMembers(teamId);
        members.forEach(member -> member.setOnline(wsSessionManager.isOnline(member.getUserId())));
        return members;
    }

    @Override
    @Transactional
    public void removeMember(Long userId, Long teamId, Long targetUserId) {
        requireOwner(teamId, userId);
        if (userId.equals(targetUserId)) {
            throw new BizException(400, "不能移除自己");
        }
        TeamMemberEntity target = getMembership(teamId, targetUserId);
        chats.revoke(teamId, targetUserId);
        teamMemberMapper.deleteById(target.getId());
    }

    @Override
    @Transactional
    public void updateMemberLevel(Long userId, Long teamId, Long targetUserId,
                                  MemberLevelRequest request) {
        requireOwner(teamId, userId);
        if (userId.equals(targetUserId)) {
            throw new BizException(400, "不能通过成员职务接口修改自己的 OWNER 身份");
        }
        TeamMemberEntity target = getMembership(teamId, targetUserId);
        target.setLevel(request.getLevel());
        teamMemberMapper.updateById(target);
    }

    @Override
    @Transactional
    public void transferOwnership(Long userId, Long teamId, TeamTransferRequest request) {
        requireOwner(teamId, userId);
        Long targetUserId = request.getUserId();
        if (userId.equals(targetUserId)) {
            throw new BizException(400, "不能转让给自己");
        }

        TeamEntity team = getTeam(teamId);
        TeamMemberEntity currentOwner = getMembership(teamId, userId);
        TeamMemberEntity nextOwner = getMembership(teamId, targetUserId);
        currentOwner.setLevel("MANAGER");
        nextOwner.setLevel("OWNER");
        team.setOwnerId(targetUserId);
        teamMemberMapper.updateById(currentOwner);
        teamMemberMapper.updateById(nextOwner);
        teamMapper.updateById(team);
    }

    private TeamEntity getTeam(Long teamId) {
        TeamEntity team = teamMapper.selectById(teamId);
        if (team == null) {
            throw new BizException(404, "团队不存在");
        }
        return team;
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

    private void requireOwner(Long teamId, Long userId) {
        if (teamMapper.lockById(teamId) == null) {
            throw new BizException(404, "团队不存在");
        }
        TeamMemberEntity member = getMembership(teamId, userId);
        if (!"OWNER".equals(member.getLevel())) {
            throw new BizException(403, "仅团队 OWNER 可执行此操作");
        }
    }

    private String generateUniqueInviteCode() {
        for (int attempt = 0; attempt < 10; attempt++) {
            String code = String.format("%06d", RANDOM.nextInt(1_000_000));
            long count = teamMapper.selectCount(new LambdaQueryWrapper<TeamEntity>()
                    .eq(TeamEntity::getInviteCode, code));
            if (count == 0) {
                return code;
            }
        }
        throw new BizException(500, "暂时无法生成邀请码");
    }

    private TeamVO toTeamVO(TeamEntity team, String level, boolean includeInviteCode) {
        TeamVO result = new TeamVO();
        result.setId(team.getId());
        result.setTeamName(team.getTeamName());
        result.setOwnerId(team.getOwnerId());
        result.setLevel(level);
        if (includeInviteCode) {
            result.setInviteCode(team.getInviteCode());
        }
        return result;
    }
}
