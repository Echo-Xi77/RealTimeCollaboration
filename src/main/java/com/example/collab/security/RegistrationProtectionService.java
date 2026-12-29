package com.example.collab.security;

import com.example.collab.common.BizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RegistrationProtectionService {

    private static final Duration CAPTCHA_TTL = Duration.ofMinutes(5);
    private static final Duration WINDOW = Duration.ofHours(1);
    private static final Duration FAILURE_WINDOW = Duration.ofMinutes(10);
    private static final Duration BLOCK_DURATION = Duration.ofMinutes(30);
    private static final int MAX_REGISTRATIONS_PER_IP = 3;
    private static final int MAX_FAILURES_BEFORE_BLOCK = 8;

    private final boolean registrationEnabled;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, AttemptWindow> attempts = new ConcurrentHashMap<>();
    private final Map<String, CaptchaChallenge> challenges = new ConcurrentHashMap<>();

    public RegistrationProtectionService(
            @Value("${collab.security.registration-enabled:true}") boolean registrationEnabled) {
        this.registrationEnabled = registrationEnabled;
    }

    public CaptchaChallenge createCaptcha() {
        int left = 1 + random.nextInt(9);
        int right = 1 + random.nextInt(9);
        String id = UUID.randomUUID().toString();
        Instant expiresAt = Instant.now().plus(CAPTCHA_TTL);
        challenges.put(id, new CaptchaChallenge(id, left + " + " + right + " = ?", left + right, expiresAt));
        return new CaptchaChallenge(id, left + " + " + right + " = ?", 0, expiresAt);
    }

    public void check(String ip, String captchaId, String captchaAnswer) {
        if (!registrationEnabled) {
            throw new BizException(403, "当前暂不开放注册");
        }
        String safeIp = normalizeIp(ip);
        AttemptWindow window = attempts.computeIfAbsent(safeIp, ignored -> new AttemptWindow());
        Instant now = Instant.now();
        synchronized (window) {
            if (window.blockedUntil != null && window.blockedUntil.isAfter(now)) {
                throw new BizException(429, "注册请求过于频繁，请稍后再试");
            }
            if (window.windowStarted == null || window.windowStarted.plus(WINDOW).isBefore(now)) {
                window.windowStarted = now;
                window.successes = 0;
            }
            if (window.successes >= MAX_REGISTRATIONS_PER_IP) {
                throw new BizException(429, "当前网络注册次数已达上限，请稍后再试");
            }
        }
        CaptchaChallenge challenge = challenges.remove(captchaId);
        if (challenge == null || challenge.expiresAt.isBefore(now)
                || !String.valueOf(challenge.answer).equals(captchaAnswer == null ? "" : captchaAnswer.trim())) {
            recordFailure(safeIp);
            throw new BizException(400, "人机校验失败，请刷新后重试");
        }
    }

    public void recordSuccess(String ip) {
        AttemptWindow window = attempts.computeIfAbsent(normalizeIp(ip), ignored -> new AttemptWindow());
        synchronized (window) {
            window.successes++;
            window.failures = 0;
        }
    }

    public void recordFailure(String ip) {
        AttemptWindow window = attempts.computeIfAbsent(normalizeIp(ip), ignored -> new AttemptWindow());
        Instant now = Instant.now();
        synchronized (window) {
            if (window.failureWindowStarted == null || window.failureWindowStarted.plus(FAILURE_WINDOW).isBefore(now)) {
                window.failureWindowStarted = now;
                window.failures = 0;
            }
            window.failures++;
            if (window.failures >= MAX_FAILURES_BEFORE_BLOCK) {
                window.blockedUntil = now.plus(BLOCK_DURATION);
                window.failures = 0;
            }
        }
    }

    public static String clientIp(String forwardedFor, String remoteAddress) {
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        return remoteAddress == null || remoteAddress.isBlank() ? "unknown" : remoteAddress;
    }

    private String normalizeIp(String ip) {
        return ip == null || ip.isBlank() ? "unknown" : ip;
    }

    public record CaptchaChallenge(String id, String question, int answer, Instant expiresAt) { }

    private static final class AttemptWindow {
        private Instant windowStarted;
        private Instant failureWindowStarted;
        private Instant blockedUntil;
        private int successes;
        private int failures;
    }
}
