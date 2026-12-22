package com.aishop.module.auth;

import com.aishop.common.*;
import com.aishop.config.AuthenticatedUser;
import com.aishop.config.JwtTokenProvider;
import com.aishop.module.auth.entity.BizMember;
import com.aishop.module.auth.mapper.BizMemberMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class MemberAuthController {
    private static final int MAX_FAIL = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private final BizMemberMapper memberMapper;
    private final CaptchaService captchaService;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final CacheStore cacheStore;
    private final RateLimiterService rateLimiter;

    public MemberAuthController(BizMemberMapper memberMapper,
                                CaptchaService captchaService,
                                PasswordEncoder passwordEncoder,
                                JwtTokenProvider jwtTokenProvider,
                                CacheStore cacheStore,
                                RateLimiterService rateLimiter) {
        this.memberMapper = memberMapper;
        this.captchaService = captchaService;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.cacheStore = cacheStore;
        this.rateLimiter = rateLimiter;
    }

    public record RegisterRequest(
            @NotBlank(message = "请输入用户名")
            @Pattern(regexp = "^[a-zA-Z0-9_]{3,32}$", message = "用户名需为 3-32 位字母、数字或下划线")
            String username,
            @NotBlank(message = "请输入密码")
            @Size(min = 6, max = 32, message = "密码长度需在 6-32 位之间")
            String password,
            @NotBlank(message = "验证码不能为空") String captchaId,
            @NotBlank(message = "请输入验证码") String captchaCode) {}

    public record LoginRequest(
            @NotBlank(message = "请输入用户名") String username,
            @NotBlank(message = "请输入密码") String password,
            @NotBlank(message = "验证码不能为空") String captchaId,
            @NotBlank(message = "请输入验证码") String captchaCode) {}

    @PostMapping("/register")
    public Result<Map<String, Object>> register(@Valid @RequestBody RegisterRequest req, HttpServletRequest http) {
        rateLimiter.checkLimit("reg:ip:" + http.getRemoteAddr(), 5, Duration.ofHours(1));
        captchaService.verifyAndConsume(req.captchaId(), req.captchaCode());

        Long existing = memberMapper.selectCount(new LambdaQueryWrapper<BizMember>()
                .eq(BizMember::getUsername, req.username()));
        if (existing != null && existing > 0) {
            throw new BusinessException(ErrorCode.USERNAME_EXISTS);
        }

        BizMember m = new BizMember();
        m.setUsername(req.username());
        m.setPasswordHash(passwordEncoder.encode(req.password()));
        m.setStatus(1);
        m.setLastLoginIp(http.getRemoteAddr());
        m.setLastLoginAt(LocalDateTime.now());
        memberMapper.insert(m);

        String token = jwtTokenProvider.createMemberToken(m.getId(), m.getUsername());
        return Result.success(Map.of(
                "token", token,
                "expiresIn", jwtTokenProvider.getMemberExpireSeconds(),
                "user", Map.of("id", m.getId(), "username", m.getUsername())
        ));
    }

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@Valid @RequestBody LoginRequest req, HttpServletRequest http) {
        String ip = http.getRemoteAddr();
        rateLimiter.checkLimit("login:ip:" + ip, 10, Duration.ofMinutes(1));
        captchaService.verifyAndConsume(req.captchaId(), req.captchaCode());

        String lockKey = "login:fail:member:" + req.username() + ":" + ip;
        String failsStr = cacheStore.get(lockKey);
        if (failsStr != null && Integer.parseInt(failsStr) >= MAX_FAIL) {
            throw new BusinessException(ErrorCode.ACCOUNT_LOCKED);
        }

        BizMember m = memberMapper.selectOne(new LambdaQueryWrapper<BizMember>()
                .eq(BizMember::getUsername, req.username()));
        if (m == null || m.getStatus() == 0 || !passwordEncoder.matches(req.password(), m.getPasswordHash())) {
            cacheStore.incrementWithExpire(lockKey, LOCK_DURATION);
            throw new BusinessException(ErrorCode.PASSWORD_ERROR);
        }

        cacheStore.delete(lockKey);
        m.setLastLoginIp(ip);
        m.setLastLoginAt(LocalDateTime.now());
        memberMapper.updateById(m);

        String token = jwtTokenProvider.createMemberToken(m.getId(), m.getUsername());
        return Result.success(Map.of(
                "token", token,
                "expiresIn", jwtTokenProvider.getMemberExpireSeconds(),
                "user", Map.of("id", m.getId(), "username", m.getUsername())
        ));
    }

    @PostMapping("/logout")
    public Result<Void> logout(@AuthenticationPrincipal AuthenticatedUser user) {
        if (user != null) jwtTokenProvider.revokeToken(user);
        return Result.success();
    }

    @GetMapping("/info")
    public Result<Map<String, Object>> info(@AuthenticationPrincipal AuthenticatedUser user) {
        if (user == null) throw new BusinessException(ErrorCode.UNAUTHORIZED, ErrorCode.UNAUTHORIZED.getMsg(), 401);
        return Result.success(Map.of("id", user.id(), "username", user.username(), "realm", user.realm()));
    }
}
