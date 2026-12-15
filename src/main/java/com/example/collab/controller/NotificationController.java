package com.example.collab.controller;

import com.example.collab.common.PageVO;
import com.example.collab.common.Result;
import com.example.collab.security.UserContext;
import com.example.collab.service.NotificationService;
import com.example.collab.vo.NotificationVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequestMapping("/api/notifications")
@Tag(name = "通知")
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "分页查询当前用户通知")
    public Result<PageVO<NotificationVO>> list(
            @Parameter(description = "true 未读，false 已读，省略查询全部") @RequestParam(required = false) Boolean unread,
            @RequestParam(defaultValue = "1") @Min(1) long pageNum,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize) {
        return Result.success(service.list(UserContext.requireUserId(), unread, pageNum, pageSize));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "查询当前用户未读通知数量")
    public Result<Long> unreadCount() {
        return Result.success(service.unreadCount(UserContext.requireUserId()));
    }

    @PutMapping("/{id}/read")
    @Operation(summary = "将自己的单条通知标记已读")
    public Result<Void> read(@PathVariable @Positive Long id) {
        service.read(UserContext.requireUserId(), id);
        return Result.success();
    }

    @PutMapping("/read-all")
    @Operation(summary = "将自己的全部通知标记已读")
    public Result<Void> readAll() {
        service.readAll(UserContext.requireUserId());
        return Result.success();
    }
}
