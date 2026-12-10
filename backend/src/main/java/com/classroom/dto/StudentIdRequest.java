package com.classroom.dto;

/**
 * 以学生身份发起的动作请求体（leave / heartbeat 共用）。
 * 两接口的 body 结构完全一致（只需 studentId），共用一个 record 避免重复定义。
 */
public record StudentIdRequest(String studentId) {
}
