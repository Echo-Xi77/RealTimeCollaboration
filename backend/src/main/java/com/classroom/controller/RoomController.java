package com.classroom.controller;

import com.classroom.common.BizException;
import com.classroom.common.R;
import com.classroom.dto.JoinRequest;
import com.classroom.dto.StudentIdRequest;
import com.classroom.service.RoomService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 房间生命周期 REST 接口。
 *
 * 为什么参数校验用人工判空而不是 @Validated：卡内明确要求，
 * 只需判空一个动作没必要引入 Bean Validation 的注解开销。
 *
 * ⚠️ 宪法约束：本类禁止出现任何 WebSocket/推送代码。
 * 房间变更广播由卡 5 的 ws/RoomChannelSender 实现。
 */
@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final RoomService roomService;

    /** 创建房间，无请求体。 */
    @PostMapping
    public R<Map<String, String>> create() {
        return R.ok(Map.of("roomId", roomService.createRoom()));
    }

    @PostMapping("/{roomId}/join")
    public R<Integer> join(@PathVariable String roomId, @RequestBody(required = false) JoinRequest body) {
        requireParams(roomId);
        if (body == null || isBlank(body.studentId()) || isBlank(body.nickname())) {
            throw new BizException(4001, "参数缺失：studentId 与 nickname 必填");
        }
        return R.ok(roomService.join(roomId, body.studentId(), body.nickname()));
    }

    @PostMapping("/{roomId}/leave")
    public R<Integer> leave(@PathVariable String roomId, @RequestBody(required = false) StudentIdRequest body) {
        requireParams(roomId);
        if (body == null || isBlank(body.studentId())) {
            throw new BizException(4001, "参数缺失：studentId 必填");
        }
        return R.ok(roomService.leave(roomId, body.studentId()));
    }

    @PostMapping("/{roomId}/heartbeat")
    public R<Integer> heartbeat(@PathVariable String roomId, @RequestBody(required = false) StudentIdRequest body) {
        requireParams(roomId);
        if (body == null || isBlank(body.studentId())) {
            throw new BizException(4001, "参数缺失：studentId 必填");
        }
        return R.ok(roomService.heartbeat(roomId, body.studentId()));
    }

    @GetMapping("/{roomId}")
    public R<Map<String, Object>> get(@PathVariable String roomId) {
        requireParams(roomId);
        return R.ok(roomService.getRoom(roomId));
    }

    @PostMapping("/{roomId}/close")
    public R<Void> close(@PathVariable String roomId) {
        requireParams(roomId);
        roomService.closeRoom(roomId);
        return R.ok();
    }

    private void requireParams(String roomId) {
        if (isBlank(roomId)) {
            throw new BizException(4001, "参数缺失：roomId 必填");
        }
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
