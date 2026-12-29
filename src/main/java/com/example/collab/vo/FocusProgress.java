package com.example.collab.vo;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "个人专注成长，每累计一分钟获得一点经验")
public record FocusProgress(long totalXp, int level, long currentXp, long requiredXp, int carrySeconds) {
    public static FocusProgress fromSeconds(long seconds) {
        long total = seconds / 60;
        long current = total;
        int level = 1;
        long required = 25;
        while (current >= required) {
            current -= required;
            level++;
            required += 5;
        }
        return new FocusProgress(total, level, current, required, (int) (seconds % 60));
    }
}
