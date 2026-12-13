package com.example.collab.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Validated
@Schema(description = "修改密码请求")
public class PasswordRequest {

    @NotBlank
    @Size(max = 72)
    @Schema(description = "当前密码")
    private String oldPassword;

    @NotBlank
    @Size(min = 6, max = 72)
    @Schema(description = "新密码")
    private String newPassword;

    public String getOldPassword() { return oldPassword; }
    public void setOldPassword(String oldPassword) { this.oldPassword = oldPassword; }
    public String getNewPassword() { return newPassword; }
    public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
}
