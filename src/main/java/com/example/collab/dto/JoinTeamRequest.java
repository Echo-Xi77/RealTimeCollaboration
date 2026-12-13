package com.example.collab.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

@Validated
@Schema(description = "邀请码加入团队请求")
public class JoinTeamRequest {

    @NotBlank
    @Pattern(regexp = "\\d{6}")
    @Schema(description = "六位邀请码", example = "123456")
    private String inviteCode;

    public String getInviteCode() {
        return inviteCode;
    }

    public void setInviteCode(String inviteCode) {
        this.inviteCode = inviteCode;
    }
}
