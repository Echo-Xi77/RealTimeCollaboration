package com.example.collab.controller;

import com.example.collab.common.PageVO;
import com.example.collab.common.Result;
import com.example.collab.dto.UserRoleRequest;
import com.example.collab.dto.UserStatusRequest;
import com.example.collab.security.RequirePerm;
import com.example.collab.security.UserContext;
import com.example.collab.service.UserService;
import com.example.collab.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/users")
@RequirePerm("user:manage")
@Tag(name = "用户管理")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @Operation(summary = "分页查询用户")
    public Result<PageVO<UserVO>> page(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") @Min(1) int pageNum,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") @Min(1) @Max(100) int pageSize,
            @Parameter(description = "用户名或昵称关键词") @RequestParam(required = false) String keyword) {
        return Result.success(userService.page(pageNum, pageSize, keyword));
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "启用或禁用用户")
    public Result<Void> updateStatus(@PathVariable Long id,
                                     @Valid @RequestBody UserStatusRequest request) {
        userService.updateStatus(UserContext.requireUserId(), id, request.getStatus());
        return Result.success();
    }

    @PutMapping("/{id}/role")
    @Operation(summary = "更新用户全局角色")
    public Result<Void> updateRole(@PathVariable Long id,
                                   @Valid @RequestBody UserRoleRequest request) {
        userService.updateRole(UserContext.requireUserId(), id, request.getRoleId());
        return Result.success();
    }
}
