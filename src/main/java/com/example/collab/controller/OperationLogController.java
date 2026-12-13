package com.example.collab.controller;

import com.example.collab.common.PageVO;
import com.example.collab.common.Result;
import com.example.collab.security.RequirePerm;
import com.example.collab.service.OperationLogService;
import com.example.collab.vo.OperationLogVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/logs")
@RequirePerm("log:view")
@Tag(name = "操作日志")
public class OperationLogController {

    private final OperationLogService service;

    public OperationLogController(OperationLogService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "管理员分页查询操作日志")
    public Result<PageVO<OperationLogVO>> page(
            @Parameter(description = "操作用户 ID，可省略") @RequestParam(required = false) @Positive Long userId,
            @RequestParam(defaultValue = "1") @Min(1) long pageNum,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) long pageSize) {
        return Result.success(service.page(userId, pageNum, pageSize));
    }
}
