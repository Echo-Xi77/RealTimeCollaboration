package com.example.collab.controller;

import com.example.collab.common.Result;
import com.example.collab.dto.FocusFinishRequest;
import com.example.collab.dto.FocusStartRequest;
import com.example.collab.security.UserContext;
import com.example.collab.service.FocusService;
import com.example.collab.vo.FocusMyVO;
import com.example.collab.vo.FocusVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequestMapping("/api/focus")
@Tag(name = "番茄钟")
public class FocusController {

    private final FocusService focusService;

    public FocusController(FocusService focusService) {
        this.focusService = focusService;
    }

    @PostMapping("/start")
    @Operation(summary = "在指派给自己的任务上开始专注")
    public Result<FocusVO> start(@Valid @RequestBody FocusStartRequest request) {
        return Result.success(focusService.start(UserContext.requireUserId(), request));
    }

    @PostMapping("/finish")
    @Operation(summary = "结束自己的专注，重复结束返回已有结果")
    public Result<FocusVO> finish(@Valid @RequestBody FocusFinishRequest request) {
        return Result.success(focusService.finish(UserContext.requireUserId(), request));
    }

    @GetMapping("/my")
    @Operation(summary = "查询我的进行中专注和今日累计时长")
    public Result<FocusMyVO> my() {
        return Result.success(focusService.my(UserContext.requireUserId()));
    }
}
