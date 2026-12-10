package com.classroom.ws;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 房间事件推送的唯一出口（宪法约束：推送逻辑只允许出现在本类）。
 *
 * 为什么统一走这里：REST Controller 禁止出现推送代码，Service 层
 * 只负责"发生了什么"，"怎么推给谁"收敛在本类，后续换广播策略
 * （如改用户队列 /queue）只动这一个文件。
 *
 * 信封统一为 {type, data, ts}：type 供前端 switch 分发，
 * ts 供客户端按接收时间排序与对表。
 */
@Component
@RequiredArgsConstructor
public class RoomChannelSender {

    /** ObjectMapper 线程安全，静态复用 */
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final SimpMessagingTemplate messagingTemplate;

    /**
     * 广播房间事件到 /topic/room/{roomId}。
     * data 由调用方决定粒度（卡 5 拍板：只带变更者 + memberCount）。
     */
    public void send(String roomId, String type, Object data) {
        Map<String, Object> envelope = new LinkedHashMap<>();
        envelope.put("type", type);
        envelope.put("data", data);
        envelope.put("ts", System.currentTimeMillis());
        messagingTemplate.convertAndSend("/topic/room/" + roomId, envelope);
    }
}
