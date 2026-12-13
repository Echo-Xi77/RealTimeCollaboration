package com.example.collab.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "用户登录请求")
public class LoginRequest {

    @NotBlank
    @Size(max = 50)
    @Schema(description = "登录名", example = "admin")
    private String username;

    @NotBlank
    @Size(max = 72)
    @Schema(description = "登录密码", example = "123456")
    private String password;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
