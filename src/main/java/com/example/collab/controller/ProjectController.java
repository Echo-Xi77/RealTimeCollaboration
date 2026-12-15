package com.example.collab.controller;

import com.example.collab.common.Result;
import com.example.collab.dto.ProjectCreateRequest;
import com.example.collab.dto.ProjectUpdateRequest;
import com.example.collab.security.UserContext;
import com.example.collab.service.ProjectService;
import com.example.collab.vo.ProjectVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Validated
@RestController
@RequestMapping("/api/projects")
@Tag(name = "项目")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @PostMapping
    @Operation(summary = "创建团队项目")
    public Result<ProjectVO> create(@Valid @RequestBody ProjectCreateRequest request) {
        return Result.success(projectService.create(UserContext.requireUserId(), request));
    }

    @GetMapping
    @Operation(summary = "查询团队项目及任务统计")
    public Result<List<ProjectVO>> list(
            @Parameter(description = "团队 ID") @RequestParam @NotNull @Positive Long teamId) {
        return Result.success(projectService.list(UserContext.requireUserId(), teamId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "查询单个进行中项目及任务统计（需为所属团队成员）")
    public Result<ProjectVO> get(@PathVariable @Positive Long id) {
        return Result.success(projectService.get(UserContext.requireUserId(), id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新项目")
    public Result<ProjectVO> update(@PathVariable @Positive Long id,
                                    @Valid @RequestBody ProjectUpdateRequest request) {
        return Result.success(projectService.update(UserContext.requireUserId(), id, request));
    }

    @PutMapping("/{id}/archive")
    @Operation(summary = "归档项目")
    public Result<Void> archive(@PathVariable @Positive Long id) {
        projectService.archive(UserContext.requireUserId(), id);
        return Result.success();
    }
}
