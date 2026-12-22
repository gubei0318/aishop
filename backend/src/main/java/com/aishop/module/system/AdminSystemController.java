package com.aishop.module.system;

import com.aishop.common.BusinessException;
import com.aishop.common.ErrorCode;
import com.aishop.common.Result;
import com.aishop.module.system.entity.SysMenu;
import com.aishop.module.system.entity.SysOperLog;
import com.aishop.module.system.entity.SysRole;
import com.aishop.module.system.entity.SysUser;
import com.aishop.module.system.mapper.SysMenuMapper;
import com.aishop.module.system.mapper.SysOperLogMapper;
import com.aishop.module.system.mapper.SysRoleMapper;
import com.aishop.module.system.mapper.SysUserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/v1/admin/sys")
public class AdminSystemController {
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final SysOperLogMapper operLogMapper;
    private final PasswordEncoder passwordEncoder;

    public AdminSystemController(SysUserMapper userMapper,
                                 SysRoleMapper roleMapper,
                                 SysMenuMapper menuMapper,
                                 SysOperLogMapper operLogMapper,
                                 PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.menuMapper = menuMapper;
        this.operLogMapper = operLogMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/users")
    @PreAuthorize("@ss.hasPermi('sys:user')")
    public Result<List<Map<String, Object>>> listUsers() {
        List<SysUser> users = userMapper.selectList(new LambdaQueryWrapper<SysUser>().orderByAsc(SysUser::getId));
        return Result.success(users.stream().map(u -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", u.getId());
            m.put("userName", u.getUserName());
            m.put("nickName", u.getNickName());
            m.put("status", u.getStatus());
            m.put("loginIp", u.getLoginIp());
            m.put("loginTime", u.getLoginTime());
            m.put("roleIds", userMapper.selectRoleIdsByUserId(u.getId()));
            return m;
        }).toList());
    }

    @PostMapping("/users")
    @PreAuthorize("@ss.hasPermi('sys:user')")
    @OperLog(title = "创建管理员", businessType = "INSERT")
    public Result<Void> createUser(@RequestBody Map<String, Object> body) {
        String userName = String.valueOf(body.getOrDefault("userName", "")).trim();
        String nickName = String.valueOf(body.getOrDefault("nickName", "")).trim();
        String password = String.valueOf(body.getOrDefault("password", ""));
        if (userName.isBlank() || password.length() < 6) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "账号不能为空且密码至少 6 位", 400);
        }
        SysUser u = new SysUser();
        u.setUserName(userName);
        u.setNickName(nickName.isBlank() ? userName : nickName);
        u.setPassword(passwordEncoder.encode(password));
        u.setStatus(1);
        userMapper.insert(u);
        Object roleIdsObj = body.get("roleIds");
        if (roleIdsObj instanceof List<?> list) {
            for (Object r : list) {
                userMapper.insertUserRole(u.getId(), Long.valueOf(String.valueOf(r)));
            }
        }
        return Result.success();
    }

    @DeleteMapping("/users/{id}")
    @PreAuthorize("@ss.hasPermi('sys:user')")
    @OperLog(title = "删除管理员", businessType = "DELETE")
    public Result<Void> deleteUser(@PathVariable Long id) {
        if (Long.valueOf(1L).equals(id)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "内置超级管理员禁止删除", 400);
        }
        userMapper.deleteById(id);
        return Result.success();
    }

    @GetMapping("/roles")
    @PreAuthorize("@ss.hasPermi('sys:role')")
    public Result<List<SysRole>> listRoles() {
        return Result.success(roleMapper.selectList(new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getRoleSort)));
    }

    @GetMapping("/menus")
    @PreAuthorize("@ss.hasPermi('sys:menu')")
    public Result<List<SysMenu>> listMenus() {
        return Result.success(menuMapper.selectList(new LambdaQueryWrapper<SysMenu>().orderByAsc(SysMenu::getOrderNum)));
    }

    @DeleteMapping("/menus/{id}")
    @PreAuthorize("@ss.hasPermi('sys:menu')")
    @OperLog(title = "删除菜单", businessType = "DELETE")
    public Result<Void> deleteMenu(@PathVariable Long id) {
        Long children = menuMapper.selectCount(new LambdaQueryWrapper<SysMenu>().eq(SysMenu::getParentId, id));
        if (children != null && children > 0) {
            throw new BusinessException(ErrorCode.MENU_HAS_CHILDREN);
        }
        menuMapper.deleteById(id);
        return Result.success();
    }

    @GetMapping("/logs")
    @PreAuthorize("@ss.hasPermi('sys:log')")
    public Result<List<SysOperLog>> listLogs() {
        return Result.success(operLogMapper.selectList(new LambdaQueryWrapper<SysOperLog>()
                .orderByDesc(SysOperLog::getId)
                .last("LIMIT 100")));
    }
}
