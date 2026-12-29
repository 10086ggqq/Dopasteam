package com.example.demo.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.example.demo.entity.User;
import com.example.demo.mapper.UserMapper;
import com.example.demo.service.CartService;
import com.example.demo.service.OrderService;
import com.example.demo.service.UserService;
import com.example.demo.service.WishlistService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    // 64 位小写十六进制（前端 SHA-256 后的设备指纹）
    private static final String DEVICE_PATTERN = "^[0-9a-f]{64}$";
    // 登录账号允许中英文、数字、下划线、短横线（杜绝引号、尖括号等危险载荷入库）
    private static final String USERNAME_PATTERN = "^[a-zA-Z0-9_\\-\\u4e00-\\u9fa5]{3,20}$";
    private static final String EMAIL_PATTERN = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$";

    // 防暴力破解限流参数
    private static final String LOGIN_IP_KEY = "sec:login:ip:";
    private static final String LOGIN_USER_KEY = "sec:login:user:";
    private static final int IP_MAX_FAILS = 20;          // 同一 IP 10 分钟内最多失败 20 次
    private static final Duration IP_WINDOW = Duration.ofMinutes(10);
    private static final int USER_MAX_FAILS = 5;         // 同一账号连续失败 5 次锁定 10 分钟
    private static final Duration USER_LOCK_TIME = Duration.ofMinutes(10);
    // 注册接口短窗口限流：同一 IP 每分钟最多尝试注册 5 次（防脚本高频刷接口）
    private static final String REGISTER_IP_RATE_KEY = "sec:reg:rate:";

    @Resource
    private CartService cartService;
    @Resource
    private WishlistService wishlistService;
    @Resource
    private OrderService orderService;
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    /**
     * 注册入口加 synchronized：把并发的批量注册请求串行化，防止多个脚本请求同时通过“数量检查”后一起入库。
     */
    @Override
    public synchronized User register(String username, String password, String name, String email,
                                      String deviceId, String cookieDeviceId, String ip) {
        // 0) 短窗口限流：防止脚本用垃圾数据高频刷注册接口消耗资源
        checkRegisterRate(ip);

        // 1) 参数格式与长度校验
        if (StrUtil.isBlank(username) || StrUtil.isBlank(password)) {
            throw new RuntimeException("账号和密码不能为空");
        }
        if (!username.matches(USERNAME_PATTERN)) {
            throw new RuntimeException("账号需为 3~20 位的中文、字母、数字、下划线或短横线");
        }
        if (password.length() < 6) {
            throw new RuntimeException("密码长度不能少于 6 位");
        }
        // 限制最大长度，防止超长字符串消耗资源及 BCrypt 72 字节截断问题
        if (password.length() > 64) {
            throw new RuntimeException("密码长度不能超过 64 位");
        }
        if (password.equals(username)) {
            throw new RuntimeException("密码不能与登录账号相同");
        }
        validateProfile(name, email);

        // 2) 防脚本校验：必须携带浏览器采集的合法设备指纹，直接调接口随便传参的一律拒绝
        if (StrUtil.isBlank(deviceId) || !deviceId.matches(DEVICE_PATTERN)) {
            throw new RuntimeException("缺少有效的设备标识，请通过正常网页进行注册");
        }

        // 3) 用户总数最多 200 个
        long totalUsers = count();
        if (totalUsers >= MAX_USERS) {
            throw new RuntimeException("用户总数已达上限（最多 " + MAX_USERS + " 人），暂不支持新用户注册");
        }

        // 一个月窗口：按自然月往前推一个月
        LocalDateTime oneMonthAgo = LocalDateTime.now().minusMonths(1);

        // 4) 同一 IP 一个月内只能注册一个新账号
        if (StrUtil.isNotBlank(ip)) {
            long ipCount = count(new LambdaQueryWrapper<User>()
                    .eq(User::getRegisterIp, ip)
                    .ge(User::getCreateTime, oneMonthAgo));
            if (ipCount > 0) {
                throw new RuntimeException("同一 IP 一个月内只能注册 1 个新账号，您当前网络的 IP 本月已注册过");
            }
        }

        // 5) 同一台设备一个月内只能注册一个新账号（同时校验浏览器 Cookie 防篡改）
        List<String> deviceKeys = new ArrayList<>();
        deviceKeys.add(deviceId);
        if (StrUtil.isNotBlank(cookieDeviceId) && cookieDeviceId.matches(DEVICE_PATTERN) && !deviceKeys.contains(cookieDeviceId)) {
            deviceKeys.add(cookieDeviceId);
        }
        long deviceCount = count(new LambdaQueryWrapper<User>()
                .in(User::getRegisterDevice, deviceKeys)
                .ge(User::getCreateTime, oneMonthAgo));
        if (deviceCount > 0) {
            throw new RuntimeException("同一台设备一个月内只能注册 1 个新账号，请勿重复注册");
        }

        if (count(new LambdaQueryWrapper<User>().eq(User::getUsername, username)) > 0) {
            throw new RuntimeException("该账号已被注册");
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(BCrypt.hashpw(password, BCrypt.gensalt()));
        // 昵称默认与账号相同
        user.setName(StrUtil.isBlank(name) ? username : name);
        user.setEmail(StrUtil.isBlank(email) ? null : email.trim());
        user.setRegisterIp(ip);
        user.setRegisterDevice(deviceId);
        user.setCreateTime(LocalDateTime.now());
        save(user);
        return user;
    }

    /**
     * 对原有的后台 CRUD 新增也做 200 人上限保护（数据库触发器另做兜底）
     */
    @Override
    public boolean save(User entity) {
        if (entity != null && count() >= MAX_USERS) {
            throw new RuntimeException("用户总数已达上限（最多 " + MAX_USERS + " 人），无法继续新增用户");
        }
        return baseMapper.insert(entity) > 0;
    }

    @Override
    public User login(String username, String password, String ip) {
        if (StrUtil.isBlank(username) || StrUtil.isBlank(password)) {
            throw new RuntimeException("请输入账号和密码");
        }
        // 长度保护，避免超长输入直接参与查询/BCrypt
        if (username.length() > 50 || password.length() > 128) {
            throw new RuntimeException("账号或密码错误");
        }

        String normIp = StrUtil.isBlank(ip) ? "unknown" : ip;
        String userKey = LOGIN_USER_KEY + username;
        String ipKey = LOGIN_IP_KEY + normIp;

        // 先做限流检查（在 BCrypt 校验之前拦截，保护 CPU 不被恶意爆破拖垮）
        checkLoginBlocked(userKey, ipKey);

        User user = getOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username).last("limit 1"));
        boolean ok = user != null && StrUtil.isNotBlank(user.getPassword())
                && user.getPassword().startsWith("$2") && BCrypt.checkpw(password, user.getPassword());

        if (!ok) {
            recordLoginFail(userKey, ipKey);
            // 统一返回“账号或密码错误”，不区分“账号不存在”与“密码错误”，防止账号枚举
            throw new RuntimeException("账号或密码错误");
        }

        // 登录成功清除该账号的失败计数（保留 IP 计数窗口继续统计，防密码喷洒）
        try {
            stringRedisTemplate.delete(userKey);
        } catch (Exception e) {
            log.warn("清理登录失败计数失败: {}", e.getMessage());
        }
        return user;
    }

    private void checkLoginBlocked(String userKey, String ipKey) {
        try {
            String ipFails = stringRedisTemplate.opsForValue().get(ipKey);
            if (ipFails != null && Long.parseLong(ipFails) >= IP_MAX_FAILS) {
                throw new RuntimeException("登录尝试过于频繁，请 10 分钟后再试");
            }
            String userFails = stringRedisTemplate.opsForValue().get(userKey);
            if (userFails != null && Long.parseLong(userFails) >= USER_MAX_FAILS) {
                throw new RuntimeException("密码错误次数过多，该账号已临时锁定，请 10 分钟后再试");
            }
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            // Redis 短暂不可用时降级放行，不影响正常登录可用性
            log.warn("Redis 限流检查异常，降级放行: {}", e.getMessage());
        }
    }

    private void recordLoginFail(String userKey, String ipKey) {
        try {
            Long u = stringRedisTemplate.opsForValue().increment(userKey);
            if (u != null && u == 1L) {
                stringRedisTemplate.expire(userKey, USER_LOCK_TIME);
            } else if (u != null && u < USER_MAX_FAILS) {
                // 滚动延长锁定窗口为最后一次失败后 10 分钟
                stringRedisTemplate.expire(userKey, USER_LOCK_TIME);
            }
            Long i = stringRedisTemplate.opsForValue().increment(ipKey);
            if (i != null && i == 1L) {
                stringRedisTemplate.expire(ipKey, IP_WINDOW);
            }
        } catch (Exception e) {
            log.warn("记录登录失败次数异常: {}", e.getMessage());
        }
    }

    private void checkRegisterRate(String ip) {
        if (StrUtil.isBlank(ip)) return;
        String key = REGISTER_IP_RATE_KEY + ip;
        try {
            Long n = stringRedisTemplate.opsForValue().increment(key);
            if (n != null && n == 1L) {
                stringRedisTemplate.expire(key, Duration.ofMinutes(1));
            }
            if (n != null && n > 5) {
                throw new RuntimeException("注册请求过于频繁，请稍后再试");
            }
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            log.warn("注册限流 Redis 异常: {}", e.getMessage());
        }
    }

    private void validateProfile(String name, String email) {
        if (StrUtil.isNotBlank(name)) {
            String n = name.trim();
            if (n.length() > 30) {
                throw new RuntimeException("昵称长度不能超过 30 个字符");
            }
            if (n.contains("<") || n.contains(">") || n.chars().anyMatch(Character::isISOControl)) {
                throw new RuntimeException("昵称不能包含尖括号或控制字符");
            }
        }
        if (StrUtil.isNotBlank(email)) {
            String e = email.trim();
            if (e.length() > 50 || !e.matches(EMAIL_PATTERN)) {
                throw new RuntimeException("邮箱格式不正确");
            }
        }
    }

    @Override
    public Map<String, Object> me() {
        Map<String, Object> m = new HashMap<>();
        if (!StpUtil.isLogin()) {
            m.put("loggedIn", false);
            return m;
        }
        User user = getById(StpUtil.getLoginIdAsLong());
        m.put("loggedIn", true);
        m.put("user", user);
        m.put("cartCount", cartService.countMy());
        m.put("wishlistCount", wishlistService.countMy());
        m.put("libraryCount", orderService.myLibrary().size());
        return m;
    }
}
