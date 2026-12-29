package com.example.demo.service.impl;

import cn.dev33.satoken.stp.StpInterface;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.demo.entity.User;
import com.example.demo.mapper.UserMapper;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Sa-Token 自定义权限/角色加载实现
 * 安全整改：不再给所有登录用户发放 admin / user.* 权限，仅配置在 app.admin-usernames 中的管理员账号拥有管理员权限。
 */
@Component
public class StpInterfaceImpl implements StpInterface {

    @Resource
    private UserMapper userMapper;

    // 管理员账号白名单（逗号分隔），默认无内置管理员，通过环境变量 APP_ADMIN_USERNAMES 或配置指定
    @Value("${app.admin-usernames:}")
    private String adminUsernames;

    private boolean isAdminUser(Object loginId) {
        if (loginId == null || StrUtil.isBlank(adminUsernames)) {
            return false;
        }
        try {
            Long uid = Long.valueOf(loginId.toString());
            User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                    .select(User::getId, User::getUsername)
                    .eq(User::getId, uid).last("limit 1"));
            if (user == null || StrUtil.isBlank(user.getUsername())) {
                return false;
            }
            List<String> admins = Arrays.stream(adminUsernames.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
            return admins.contains(user.getUsername());
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        List<String> list = new ArrayList<>();
        if (isAdminUser(loginId)) {
            list.add("admin");
            list.add("user.list");
            list.add("user.add");
            list.add("user.update");
            list.add("user.delete");
            list.add("user.get");
        }
        return list;
    }

    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        List<String> list = new ArrayList<>();
        if (isAdminUser(loginId)) {
            list.add("admin");
        }
        return list;
    }
}
