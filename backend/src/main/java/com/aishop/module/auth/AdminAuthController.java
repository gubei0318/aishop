package com.aishop.module.auth;

import com.aishop.common.*;
import com.aishop.config.AuthenticatedUser;
import com.aishop.config.JwtTokenProvider;
import com.aishop.module.system.entity.SysMenu;
import com.aishop.module.system.entity.SysUser;
import com.aishop.module.system.mapper.SysMenuMapper;
import com.aishop.module.system.mapper.SysUserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/v1/admin/auth")
public class AdminAuthController {
    private static final int MAX_FAIL = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private final SysUserMapper userMapper;
    private final SysMenuMapper menuMapper;
    private final CaptchaService captchaService;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final CacheStore cacheStore;
    private final RateLimiterService rateLimiter;

    public AdminAuthController(SysUserMapper userMapper,
                               SysMenuMapper menuMapper,
                               CaptchaService captchaService,
                               PasswordEncoder passwordEncoder,
                               JwtTokenProvider jwtTokenProvider,
                               CacheStore cacheStore,
                               RateLimiterService rateLimiter) {
        this.userMapper = userMapper;
        this.menuMapper = menuMapper;
        this.captchaService = captchaService;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.cacheStore = cacheStore;
        this.rateLimiter = rateLimiter;
    }

    public record AdminLoginRequest(
            @NotBlank(message = "请输入管理员账号") String username,
            @NotBlank(message = "请输入密码") String password,
            @NotBlank(message = "验证码不能为空") String captchaId,
            @NotBlank(message = "请输入验证码") String captchaCode) {}

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@Valid @RequestBody AdminLoginRequest req, HttpServletRequest http) {
        String ip = http.getRemoteAddr();
        rateLimiter.checkLimit("adminlogin:ip:" + ip, 5, Duration.ofMinutes(1));
        captchaService.verifyAndConsume(req.captchaId(), req.captchaCode());

        String lockKey = "login:fail:admin:" + req.username() + ":" + ip;
        String failsStr = cacheStore.get(lockKey);
        if (failsStr != null && Integer.parseInt(failsStr) >= MAX_FAIL) {
            throw new BusinessException(ErrorCode.ACCOUNT_LOCKED);
        }

        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUserName, req.username()));
        if (user == null || user.getStatus() == 0 || !passwordEncoder.matches(req.password(), user.getPassword())) {
            cacheStore.incrementWithExpire(lockKey, LOCK_DURATION);
            throw new BusinessException(ErrorCode.PASSWORD_ERROR);
        }

        cacheStore.delete(lockKey);
        user.setLoginIp(ip);
        user.setLoginTime(LocalDateTime.now());
        userMapper.updateById(user);

        List<String> roles = userMapper.selectRoleKeysByUserId(user.getId());
        Set<String> perms = new HashSet<>(userMapper.selectPermsByUserId(user.getId()));
        if (roles.contains("admin")) {
            perms.add("*:*:*");
        }

        String token = jwtTokenProvider.createAdminToken(user.getId(), user.getUserName(), perms);
        return Result.success(Map.of(
                "token", token,
                "expiresIn", jwtTokenProvider.getAdminExpireSeconds()
        ));
    }

    @PostMapping("/logout")
    public Result<Void> logout(@AuthenticationPrincipal AuthenticatedUser user) {
        if (user != null) jwtTokenProvider.revokeToken(user);
        return Result.success();
    }

    @GetMapping("/info")
    public Result<Map<String, Object>> info(@AuthenticationPrincipal AuthenticatedUser user) {
        SysUser sysUser = userMapper.selectById(user.id());
        if (sysUser == null) throw new BusinessException(ErrorCode.UNAUTHORIZED, ErrorCode.UNAUTHORIZED.getMsg(), 401);
        List<String> roles = userMapper.selectRoleKeysByUserId(user.id());
        List<SysMenu> menus = menuMapper.selectList(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getMenuType, "C")
                .eq(SysMenu::getVisible, 1)
                .eq(SysMenu::getStatus, 1)
                .orderByAsc(SysMenu::getOrderNum));
        List<SysMenu> visibleMenus = roles.contains("admin") ? menus :
                menus.stream().filter(m -> m.getPerms() == null || user.hasPermission(m.getPerms())).toList();

        return Result.success(Map.of(
                "id", sysUser.getId(),
                "username", sysUser.getUserName(),
                "nickName", sysUser.getNickName(),
                "roles", roles,
                "permissions", user.permissions(),
                "menus", visibleMenus
        ));
    }
}
