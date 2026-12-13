package com.example.collab.vo;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "在线成员及在本团队的专注情况")
public record OnlineMemberVO(
        @Schema(description = "用户 ID") Long userId,
        @Schema(description = "昵称") String nickname,
        @Schema(description = "团队职务") String level,
        @Schema(description = "是否在线") boolean online,
        @Schema(description = "正在专注的本团队任务标题，无则为空") String taskTitle,
        @Schema(description = "剩余分钟，无本团队专注则为 0") long remainMinutes) {
}
