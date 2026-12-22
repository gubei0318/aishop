package com.aishop.config;

import com.aishop.module.auth.entity.BizMember;
import com.aishop.module.auth.mapper.BizMemberMapper;
import com.aishop.module.catalog.entity.BizProductSku;
import com.aishop.module.catalog.mapper.BizProductSkuMapper;
import com.aishop.module.inventory.CardInventoryService;
import com.aishop.module.inventory.mapper.BizCardInventoryMapper;
import com.aishop.module.system.entity.SysUser;
import com.aishop.module.system.mapper.SysUserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Component
@Profile({"dev", "local", "test"})
public class DevDataInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DevDataInitializer.class);

    private final SysUserMapper userMapper;
    private final BizMemberMapper memberMapper;
    private final BizProductSkuMapper skuMapper;
    private final BizCardInventoryMapper cardMapper;
    private final CardInventoryService cardService;
    private final PasswordEncoder passwordEncoder;

    private final String adminPwd;
    private final String operatorPwd;
    private final String demoMemberPwd;

    public DevDataInitializer(SysUserMapper userMapper,
                              BizMemberMapper memberMapper,
                              BizProductSkuMapper skuMapper,
                              BizCardInventoryMapper cardMapper,
                              CardInventoryService cardService,
                              PasswordEncoder passwordEncoder,
                              @Value("${aishop.dev.admin-password:Admin@123456}") String adminPwd,
                              @Value("${aishop.dev.operator-password:Ops@123456}") String operatorPwd,
                              @Value("${aishop.dev.demo-member-password:Demo@123456}") String demoMemberPwd) {
        this.userMapper = userMapper;
        this.memberMapper = memberMapper;
        this.skuMapper = skuMapper;
        this.cardMapper = cardMapper;
        this.cardService = cardService;
        this.passwordEncoder = passwordEncoder;
        this.adminPwd = adminPwd;
        this.operatorPwd = operatorPwd;
        this.demoMemberPwd = demoMemberPwd;
    }

    @Override
    public void run(ApplicationArguments args) {
        seedAdmin("admin", "超级管理员", adminPwd, 1L);
        seedAdmin("operator", "运营查看员", operatorPwd, 2L);

        if (memberMapper.selectCount(new LambdaQueryWrapper<BizMember>().eq(BizMember::getUsername, "demo_user")) == 0) {
            BizMember m = new BizMember();
            m.setUsername("demo_user");
            m.setPasswordHash(passwordEncoder.encode(demoMemberPwd));
            m.setStatus(1);
            memberMapper.insert(m);
        }

        if (cardMapper.selectCount(null) == 0) {
            List<BizProductSku> skus = skuMapper.selectList(null);
            for (BizProductSku sku : skus) {
                int count = sku.getId() == 6L ? 10 : 12;
                String batch = IntStream.rangeClosed(1, count)
                        .mapToObj(i -> String.format("AISHOP-SKU%02d-KEY%04d-DEMO", sku.getId(), i))
                        .collect(Collectors.joining("\n"));
                cardService.batchImport(sku.getId(), batch, "dev-seed");
            }
            log.info("已为 {} 个 SKU 初始化 AES-256-GCM 加密演示卡密库存", skus.size());
        }
    }

    private void seedAdmin(String username, String nickName, String rawPwd, Long roleId) {
        if (userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUserName, username)) > 0) {
            return;
        }
        SysUser u = new SysUser();
        u.setUserName(username);
        u.setNickName(nickName);
        u.setPassword(passwordEncoder.encode(rawPwd));
        u.setStatus(1);
        userMapper.insert(u);
        userMapper.insertUserRole(u.getId(), roleId);
    }
}
