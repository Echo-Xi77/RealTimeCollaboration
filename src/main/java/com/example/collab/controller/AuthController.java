package com.example.collab.controller;

import com.example.collab.common.Result;
import com.example.collab.dto.LoginRequest;
import com.example.collab.dto.PasswordRequest;
import com.example.collab.dto.RegisterRequest;
import com.example.collab.security.UserContext;
import com.example.collab.service.AuthService;
import com.example.collab.vo.AuthInfoVO;
import com.example.collab.vo.LoginVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.servlet.http.HttpServletRequest;
import com.example.collab.security.RegistrationProtectionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Validated
@RestController
@RequestMapping("/api/auth")
@Tag(name = "认证")
public class AuthController {

    private static final Logger LOG = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;
    private final RegistrationProtectionService registrationProtection;

    public AuthController(AuthService authService, RegistrationProtectionService registrationProtection) {
        this.authService = authService;
        this.registrationProtection = registrationProtection;
    }

    @GetMapping("/captcha")
    @Operation(summary = "获取注册人机校验")
    public Result<RegistrationProtectionService.CaptchaChallenge> captcha() {
        return Result.success(registrationProtection.createCaptcha());
    }

    @PostMapping("/register")
    @Operation(summary = "注册普通用户")
    public Result<Void> register(@Valid @RequestBody RegisterRequest request, HttpServletRequest servletRequest) {
        String ip = RegistrationProtectionService.clientIp(
                servletRequest.getHeader("X-Forwarded-For"), servletRequest.getRemoteAddr());
        String userAgent = servletRequest.getHeader("User-Agent");
        registrationProtection.check(ip, request.getCaptchaId(), request.getCaptchaAnswer());
        try {
            authService.register(request);
            registrationProtection.recordSuccess(ip);
            LOG.info("registration_success ip={} username={} userAgent={}", ip, request.getUsername(), userAgent);
            return Result.success();
        } catch (RuntimeException exception) {
            registrationProtection.recordFailure(ip);
            LOG.warn("registration_failure ip={} username={} reason={}", ip, request.getUsername(), exception.getMessage());
            throw exception;
        }
    }

    @PostMapping("/login")
    @Operation(summary = "登录并签发 JWT")
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest request) {
        return Result.success(authService.login(request));
    }

    @GetMapping("/info")
    @Operation(summary = "获取当前用户信息和权限码")
    public Result<AuthInfoVO> info() {
        return Result.success(authService.info(UserContext.requireUserId()));
    }

    @PutMapping("/password")
    @Operation(summary = "修改当前用户密码")
    public Result<Void> updatePassword(@Valid @RequestBody PasswordRequest request) {
        authService.updatePassword(UserContext.requireUserId(), request);
        return Result.success();
    }
}
