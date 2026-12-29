package com.example.demo.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.example.demo.entity.User;

import java.util.Map;

public interface UserService extends IService<User> {

    /**
     * 全站用户总数上限：超过 200 个用户后禁止再新注册
     */
    int MAX_USERS = 200;

    /**
     * 注册（带防批量限制：同一 IP 一个月内限 1 个、同一设备一个月内限 1 个、总人数最多 200）
     */
    User register(String username, String password, String name, String email,
                  String deviceId, String cookieDeviceId, String ip);

    /**
     * 登录校验（带 IP 维度防爆破限流），成功返回用户
     */
    User login(String username, String password, String ip);

    /**
     * 当前登录用户信息及各类数量（购物车/愿望单/游戏库）
     */
    Map<String, Object> me();
}
