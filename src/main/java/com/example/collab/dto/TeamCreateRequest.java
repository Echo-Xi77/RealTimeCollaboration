package com.example.collab.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Validated
@Schema(description = "创建团队请求")
public class TeamCreateRequest {

    @NotBlank
    @Size(max = 50)
    @Schema(description = "团队名称")
    private String teamName;

    public String getTeamName() {
        return teamName;
    }

    public void setTeamName(String teamName) {
        this.teamName = teamName;
    }
}
