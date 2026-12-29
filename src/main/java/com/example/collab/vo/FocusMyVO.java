package com.example.collab.vo;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "我的进行中专注及今日累计")
public record FocusMyVO(
        @Schema(description = "进行中专注，无则为空") FocusVO ongoing,
        @Schema(description = "今日累计专注秒数，包含进行中记录的今日部分") long todayTotalSec,
        FocusProgress progress) {
}
