package com.example.collab.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@Schema(description = "更新团队成员职务请求")
public class MemberLevelRequest {

    @NotBlank
    @Pattern(regexp = "MANAGER|MEMBER")
    @Schema(description = "团队职务", example = "MANAGER")
    private String level;

    public String getLevel() {
        return level;
    }

    public void setLevel(String level) {
        this.level = level;
    }
}
