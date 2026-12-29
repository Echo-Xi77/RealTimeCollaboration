package com.example.collab.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Validated
@Schema(description = "用户注册请求")
public class RegisterRequest {

    @NotBlank
    @Size(max = 50)
    @Schema(description = "登录名", example = "alice")
    private String username;

    @NotBlank
    @Size(max = 72)
    @Schema(description = "登录密码", example = "password123")
    private String password;

    @NotBlank
    @Size(max = 50)
    @Schema(description = "显示名称", example = "Alice")
    private String nickname;

    @NotBlank
    @Size(max = 64)
    private String captchaId;

    @NotBlank
    @Size(max = 8)
    private String captchaAnswer;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getCaptchaId() { return captchaId; }
    public void setCaptchaId(String captchaId) { this.captchaId = captchaId; }
    public String getCaptchaAnswer() { return captchaAnswer; }
    public void setCaptchaAnswer(String captchaAnswer) { this.captchaAnswer = captchaAnswer; }
}
