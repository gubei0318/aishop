package com.aishop;

import com.aishop.config.ProdAdminBootstrap;
import com.aishop.module.system.entity.SysUser;
import com.aishop.module.system.mapper.SysUserMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProdAdminBootstrapTest {
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(10);

    @Test
    @DisplayName("生产 sys_user 为空且密码 >= 12 位时，自动以 BCrypt 创建超管并绑定角色 1")
    void createsSuperAdminWhenEmpty() {
        SysUserMapper mapper = mock(SysUserMapper.class);
        when(mapper.selectCount(null)).thenReturn(0L);
        doAnswer(inv -> {
            SysUser u = inv.getArgument(0);
            u.setId(10L);
            return 1;
        }).when(mapper).insert(any(SysUser.class));

        ProdAdminBootstrap bootstrap = new ProdAdminBootstrap(
                mapper, encoder, "root_admin", "StrongPass!2026", "系统超管");
        bootstrap.run(null);

        ArgumentCaptor<SysUser> captor = ArgumentCaptor.forClass(SysUser.class);
        verify(mapper).insert(captor.capture());
        verify(mapper).insertUserRole(10L, 1L);

        SysUser created = captor.getValue();
        assertThat(created.getUserName()).isEqualTo("root_admin");
        assertThat(created.getNickName()).isEqualTo("系统超管");
        assertThat(created.getStatus()).isEqualTo(1);
        assertThat(created.getCreateBy()).isEqualTo("prod-bootstrap");
        assertThat(created.getPassword()).isNotEqualTo("StrongPass!2026");
        assertThat(encoder.matches("StrongPass!2026", created.getPassword())).isTrue();
    }

    @Test
    @DisplayName("生产 sys_user 已有账号时跳过初始化")
    void skipsWhenUsersAlreadyExist() {
        SysUserMapper mapper = mock(SysUserMapper.class);
        when(mapper.selectCount(null)).thenReturn(2L);

        ProdAdminBootstrap bootstrap = new ProdAdminBootstrap(
                mapper, encoder, "root_admin", "StrongPass!2026", "系统超管");
        bootstrap.run(null);

        verify(mapper, never()).insert(any(SysUser.class));
        verify(mapper, never()).insertUserRole(anyLong(), anyLong());
    }

    @Test
    @DisplayName("生产初始管理员密码少于 12 位时拒绝启动")
    void rejectsShortPassword() {
        SysUserMapper mapper = mock(SysUserMapper.class);
        when(mapper.selectCount(null)).thenReturn(0L);

        ProdAdminBootstrap bootstrap = new ProdAdminBootstrap(
                mapper, encoder, "root_admin", "short123", "系统超管");
        assertThatThrownBy(() -> bootstrap.run(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("12");
        verify(mapper, never()).insert(any(SysUser.class));
    }

    @Test
    @DisplayName("未配置环境变量时安全跳过不报错")
    void skipsCleanlyWhenEnvMissing() {
        SysUserMapper mapper = mock(SysUserMapper.class);
        when(mapper.selectCount(null)).thenReturn(0L);

        ProdAdminBootstrap bootstrap = new ProdAdminBootstrap(mapper, encoder, "", "", "");
        bootstrap.run(null);

        verify(mapper, never()).insert(any(SysUser.class));
    }
}
