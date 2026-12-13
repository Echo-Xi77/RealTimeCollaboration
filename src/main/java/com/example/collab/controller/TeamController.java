package com.example.collab.controller;

import com.example.collab.common.Result;
import com.example.collab.dto.JoinTeamRequest;
import com.example.collab.dto.MemberLevelRequest;
import com.example.collab.dto.TeamCreateRequest;
import com.example.collab.dto.TeamTransferRequest;
import com.example.collab.dto.TeamUpdateRequest;
import com.example.collab.security.UserContext;
import com.example.collab.service.TeamService;
import com.example.collab.vo.TeamMemberVO;
import com.example.collab.vo.TeamSummaryVO;
import com.example.collab.vo.TeamVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Validated
@RestController
@RequestMapping("/api/teams")
@Tag(name = "团队")
public class TeamController {

    private final TeamService teamService;

    public TeamController(TeamService teamService) {
        this.teamService = teamService;
    }

    @PostMapping
    @Operation(summary = "创建团队并成为 OWNER")
    public Result<TeamVO> create(@Valid @RequestBody TeamCreateRequest request) {
        return Result.success(teamService.create(UserContext.requireUserId(), request));
    }

    @GetMapping("/my")
    @Operation(summary = "查询我加入的团队")
    public Result<List<TeamSummaryVO>> myTeams() {
        return Result.success(teamService.myTeams(UserContext.requireUserId()));
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新团队名称")
    public Result<TeamVO> update(@PathVariable @Positive Long id,
                                 @Valid @RequestBody TeamUpdateRequest request) {
        return Result.success(teamService.update(UserContext.requireUserId(), id, request));
    }

    @PostMapping("/{id}/invite-code/regenerate")
    @Operation(summary = "重置团队邀请码")
    public Result<TeamVO> regenerateInviteCode(@PathVariable @Positive Long id) {
        return Result.success(teamService.regenerateInviteCode(UserContext.requireUserId(), id));
    }

    @PostMapping("/join")
    @Operation(summary = "通过邀请码加入团队")
    public Result<TeamVO> join(@Valid @RequestBody JoinTeamRequest request) {
        return Result.success(teamService.join(UserContext.requireUserId(), request));
    }

    @GetMapping("/{id}/members")
    @Operation(summary = "查询团队成员和在线状态")
    public Result<List<TeamMemberVO>> members(@PathVariable @Positive Long id) {
        return Result.success(teamService.members(UserContext.requireUserId(), id));
    }

    @DeleteMapping("/{id}/members/{userId}")
    @Operation(summary = "移除团队成员")
    public Result<Void> removeMember(@PathVariable @Positive Long id,
                                     @PathVariable @Positive Long userId) {
        teamService.removeMember(UserContext.requireUserId(), id, userId);
        return Result.success();
    }

    @PutMapping("/{id}/members/{userId}/level")
    @Operation(summary = "调整团队成员职务")
    public Result<Void> updateMemberLevel(@PathVariable @Positive Long id,
                                          @PathVariable @Positive Long userId,
                                          @Valid @RequestBody MemberLevelRequest request) {
        teamService.updateMemberLevel(UserContext.requireUserId(), id, userId, request);
        return Result.success();
    }

    @PutMapping("/{id}/transfer")
    @Operation(summary = "转让团队所有权")
    public Result<Void> transferOwnership(@PathVariable @Positive Long id,
                                         @Valid @RequestBody TeamTransferRequest request) {
        teamService.transferOwnership(UserContext.requireUserId(), id, request);
        return Result.success();
    }
}
