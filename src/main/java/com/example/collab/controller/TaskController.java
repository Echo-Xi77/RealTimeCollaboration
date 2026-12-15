package com.example.collab.controller;

import com.example.collab.common.PageVO;
import com.example.collab.common.Result;
import com.example.collab.dto.TaskRequest;
import com.example.collab.dto.TaskStatusRequest;
import com.example.collab.security.UserContext;
import com.example.collab.service.TaskService;
import com.example.collab.vo.MyTaskVO;
import com.example.collab.vo.TaskVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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

@Validated
@RestController
@RequestMapping("/api/tasks")
@Tag(name = "任务")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    @PostMapping
    @Operation(summary = "创建任务")
    public Result<TaskVO> create(@Valid @RequestBody TaskRequest request) {
        return Result.success(taskService.create(UserContext.requireUserId(), request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新任务")
    public Result<TaskVO> update(@PathVariable @Positive Long id, @Valid @RequestBody TaskRequest request) {
        return Result.success(taskService.update(UserContext.requireUserId(), id, request));
    }

    @GetMapping
    @Operation(summary = "分页查询项目任务")
    public Result<PageVO<TaskVO>> list(
            @Parameter(description = "项目 ID") @RequestParam @NotNull @Positive Long projectId,
            @Parameter(description = "只看指派给当前用户的任务") @RequestParam(required = false) Boolean mine,
            @Parameter(description = "任务状态 TODO、DOING 或 DONE") @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") @Min(1) long pageNum,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize) {
        return Result.success(taskService.list(UserContext.requireUserId(), projectId, mine, status, pageNum, pageSize));
    }

    @GetMapping("/mine")
    @Operation(summary = "分页查询指派给我的任务（跨项目，含项目与团队名称）")
    public Result<PageVO<MyTaskVO>> mine(
            @Parameter(description = "任务状态 TODO、DOING 或 DONE，省略查询全部") @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") @Min(1) long pageNum,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize) {
        return Result.success(taskService.mine(UserContext.requireUserId(), status, pageNum, pageSize));
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "更新任务状态")
    public Result<TaskVO> updateStatus(@PathVariable @Positive Long id,
                                       @Valid @RequestBody TaskStatusRequest request) {
        return Result.success(taskService.updateStatus(UserContext.requireUserId(), id, request.getStatus()));
    }
}
