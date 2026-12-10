package com.classroom.service;

import com.classroom.common.BizException;
import com.classroom.ws.RoomChannelSender;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 房间生命周期与实时态服务。
 *
 * 为什么全用 StringRedisTemplate：默认 RedisTemplate 用 JDK 序列化，
 * 写进 Redis 的是二进制字节，redis-cli 里无法直接读键排障（宪法配套约束）。
 * String/Hash 两个结构配 String 序列化，键值都是明文。
 *
 * 为什么 TTL 两个 key 一起刷：房间键与成员 Hash 必须同生共死，
 * 只刷一个会出现"房间键过期但成员表还在"或反之的脏态。
 *
 * 为什么不加锁：自习室场景 last-write-wins，卡内明确不做并发控制。
 *
 * JSON 序列化用 Jackson（spring-boot-starter-web 自带）而不是 hutool：
 * 本项目依赖清单里的 hutool-core 不含 json 模块，不为此新增依赖。
 */
@Service
@RequiredArgsConstructor
public class RoomService {

    /** 房间 TTL：4 小时（卡内规定 14400 秒，键名与 TTL 不允许偏离） */
    private static final Duration ROOM_TTL = Duration.ofSeconds(14400);
    /** 房间码生成最大重试次数（SET NX 冲突则换码重试） */
    private static final int ROOM_CODE_MAX_RETRY = 5;
    /** ObjectMapper 线程安全，配置不可变后可静态复用 */
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final StringRedisTemplate redis;
    private final RoomChannelSender channelSender;

    /**
     * 创建房间：6 位纯数字房间码，SET NX EX 原子占位。
     * NX 保证并发创建同一码时只有一个成功，失败即换码重试，最多 5 次。
     */
    public String createRoom() {
        String value = writeRoomValue(System.currentTimeMillis());
        for (int i = 0; i < ROOM_CODE_MAX_RETRY; i++) {
            String roomId = String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
            Boolean ok = redis.opsForValue().setIfAbsent(roomKey(roomId), value, ROOM_TTL);
            if (Boolean.TRUE.equals(ok)) {
                return roomId;
            }
        }
        throw new BizException(4005, "房间码生成冲突次数过多，请重试");
    }

    /** 序列化房间值（简单 Map，不会失败）；失败属程序错误，包成非受检异常。 */
    private String writeRoomValue(long createdAt) {
        try {
            return OBJECT_MAPPER.writeValueAsString(Map.of("createdAt", createdAt));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("房间值序列化失败", e);
        }
    }

    /**
     * 加入房间：HSET 语义，同一 studentId 重复加入 = 覆盖昵称，幂等。
     * 成功后同时刷新两个 key 的 TTL（同生共死）。
     */
    public int join(String roomId, String studentId, String nickname) {
        requireRoom(roomId);
        redis.opsForHash().put(membersKey(roomId), studentId, nickname);
        refreshTtl(roomId);
        int count = memberCount(roomId);
        // 卡 5 拍板：data 只带变更者 + memberCount，前端先 GET 快照后订增量
        channelSender.send(roomId, "JOINED",
                Map.of("studentId", studentId, "nickname", nickname, "memberCount", count));
        return count;
    }

    /**
     * 离开房间：HDEL 幂等，人已不在房内时删除无副作用，仍返回当前人数。
     */
    public int leave(String roomId, String studentId) {
        requireRoom(roomId);
        redis.opsForHash().delete(membersKey(roomId), studentId);
        refreshTtl(roomId);
        int count = memberCount(roomId);
        channelSender.send(roomId, "LEFT",
                Map.of("studentId", studentId, "memberCount", count));
        return count;
    }

    /**
     * 心跳：房间存在 + 成员在房内双重校验，通过后只刷新 TTL，不改任何数据。
     * 成员不在房内的心跳属于非法态（比如成员表被手动清过），返回 4004。
     */
    public int heartbeat(String roomId, String studentId) {
        requireRoom(roomId);
        Boolean isMember = redis.opsForHash().hasKey(membersKey(roomId), studentId);
        if (!Boolean.TRUE.equals(isMember)) {
            throw new BizException(4004, "成员不在房间内");
        }
        refreshTtl(roomId);
        return memberCount(roomId);
    }

    /**
     * 查询房间（只读）：不刷新 TTL，避免"只看不参与"的客户端无限续期房间。
     */
    public Map<String, Object> getRoom(String roomId) {
        requireRoom(roomId);
        String json = redis.opsForValue().get(roomKey(roomId));
        Map<Object, Object> members = redis.opsForHash().entries(membersKey(roomId));

        List<Map<String, String>> memberList = new ArrayList<>();
        members.forEach((studentId, nickname) ->
                memberList.add(Map.of("studentId", String.valueOf(studentId),
                                      "nickname", String.valueOf(nickname))));

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("roomId", roomId);
        data.put("createdAt", parseCreatedAt(json));
        data.put("memberCount", members.size());
        data.put("members", memberList);
        return data;
    }

    /** 解析我们自己写入的房间值；解析不了说明数据被外部破坏，按系统异常兜底。 */
    private long parseCreatedAt(String json) {
        try {
            return OBJECT_MAPPER.readTree(json).get("createdAt").asLong();
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("房间值反序列化失败", e);
        }
    }

    /**
     * 关闭房间：DEL 两个 key。归档写 MySQL 是后续卡的事，本卡直接删除。
     */
    public void closeRoom(String roomId) {
        requireRoom(roomId);
        redis.delete(roomKey(roomId));
        redis.delete(membersKey(roomId));
        channelSender.send(roomId, "CLOSED", null);
    }

    /** 房间键不存在 = 从未创建或已过期，统一 4004。 */
    private void requireRoom(String roomId) {
        if (!Boolean.TRUE.equals(redis.hasKey(roomKey(roomId)))) {
            throw new BizException(4004, "房间不存在或已过期");
        }
    }

    private void refreshTtl(String roomId) {
        redis.expire(roomKey(roomId), ROOM_TTL);
        redis.expire(membersKey(roomId), ROOM_TTL);
    }

    private int memberCount(String roomId) {
        return redis.opsForHash().size(membersKey(roomId)).intValue();
    }

    private String roomKey(String roomId) {
        return "room:" + roomId;
    }

    private String membersKey(String roomId) {
        return "room:" + roomId + ":members";
    }
}
