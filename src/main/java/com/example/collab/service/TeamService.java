package com.example.collab.service;

import com.example.collab.dto.JoinTeamRequest;
import com.example.collab.dto.MemberLevelRequest;
import com.example.collab.dto.TeamCreateRequest;
import com.example.collab.dto.TeamTransferRequest;
import com.example.collab.dto.TeamUpdateRequest;
import com.example.collab.vo.TeamMemberVO;
import com.example.collab.vo.TeamSummaryVO;
import com.example.collab.vo.TeamVO;

import java.util.List;

public interface TeamService {
    TeamVO create(Long userId, TeamCreateRequest request);
    List<TeamSummaryVO> myTeams(Long userId);
    TeamVO update(Long userId, Long teamId, TeamUpdateRequest request);
    TeamVO regenerateInviteCode(Long userId, Long teamId);
    TeamVO join(Long userId, JoinTeamRequest request);
    List<TeamMemberVO> members(Long userId, Long teamId);
    void removeMember(Long userId, Long teamId, Long targetUserId);
    void updateMemberLevel(Long userId, Long teamId, Long targetUserId, MemberLevelRequest request);
    void transferOwnership(Long userId, Long teamId, TeamTransferRequest request);
}
