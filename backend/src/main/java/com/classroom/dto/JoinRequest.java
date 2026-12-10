package com.classroom.dto;

/**
 * 加入房间请求体。
 * record + final 字段：配合 Jackson 完成反序列化，天然不可变，
 * 且不引入 lombok @Data 的 setter 暴露面。
 */
public record JoinRequest(String studentId, String nickname) {
}
