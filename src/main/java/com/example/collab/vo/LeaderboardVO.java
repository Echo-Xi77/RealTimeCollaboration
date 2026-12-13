package com.example.collab.vo;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "项目专注时长排行条目")
public record LeaderboardVO(
        @Schema(description = "用户 ID") Long userId,
        @Schema(description = "昵称") String nickname,
        @Schema(description = "已结束专注累计秒数，按秒数降序，相同时用户 ID 升序") long focusSec) {
}
