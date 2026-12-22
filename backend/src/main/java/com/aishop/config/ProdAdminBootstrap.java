package com.aishop.config;

import com.aishop.module.system.entity.SysUser;
import com.aishop.module.system.mapper.SysUserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("prod")
public class ProdAdminBootstrap implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(ProdAdminBootstrap.class);
    private static final long SUPER_ADMIN_ROLE_ID = 1L;
    private static final int MIN_PASSWORD_LENGTH = 12;

    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final String initUsername;
    private final String initPassword;
    private final String initNickname;

    public ProdAdminBootstrap(
            SysUserMapper userMapper,
            PasswordEncoder passwordEncoder,
            @Value("${aishop.prod.init-admin-username:}") String initUsername,
            @Value("${aishop.prod.init-admin-password:}") String initPassword,
            @Value("${aishop.prod.init-admin-nickname:超级管理员}") String initNickname) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.initUsername = initUsername;
        this.initPassword = initPassword;
        this.initNickname = initNickname;
    }

    @Override
    public void run(ApplicationArguments args) {
        Long count = userMapper.selectCount(null);
        if (count != null && count > 0) {
            log.info("生产环境已存在 {} 个后台账号，跳过初始管理员引导", count);
            return;
        }
        String username = initUsername == null ? "" : initUsername.trim();
        String password = initPassword == null ? "" : initPassword;
        if (username.isEmpty() || password.isEmpty()) {
            log.warn("生产环境 sys_user 为空且未配置 INIT_ADMIN_USERNAME / INIT_ADMIN_PASSWORD，跳过初始管理员自动创建");
            return;
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalStateException("生产初始管理员密码长度不能少于 " + MIN_PASSWORD_LENGTH + " 位");
        }
        SysUser admin = new SysUser();
        admin.setUserName(username);
        admin.setNickName((initNickname == null || initNickname.isBlank()) ? "超级管理员" : initNickname.trim());
        admin.setPassword(passwordEncoder.encode(password));
        admin.setStatus(1);
        admin.setCreateBy("prod-bootstrap");
        admin.setUpdateBy("prod-bootstrap");
        userMapper.insert(admin);
        userMapper.insertUserRole(admin.getId(), SUPER_ADMIN_ROLE_ID);
        log.info("生产环境已通过环境变量初始化超级管理员账号: {}", username);
    }
}
