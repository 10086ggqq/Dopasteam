package com.example.demo.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.demo.common.Result;
import com.example.demo.entity.User;
import com.example.demo.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/user")
public class UserController {
    @Resource
    private UserService userService;

    // 设备标识 Cookie 名：注册成功后写入，一个月内有效
    public static final String DEVICE_COOKIE = "dopa_did";

    // 是否信任反向代理传来的 X-Forwarded-For / X-Real-IP（默认 false：直连模式下伪造该请求头无效，防止脚本换 IP 绕过）
    @Value("${app.trust-proxy:false}")
    private boolean trustProxy;

    // 以下后台用户管理 CRUD 仅允许具备相应权限的管理员调用，防止普通登录用户越权增删改查
    @PostMapping
    @SaCheckPermission("user.add")
    public Result save(@RequestBody User user){
        if (user.getUsername() != null && user.getPassword() != null
                && !user.getPassword().isBlank() && !user.getPassword().startsWith("$2")) {
            user.setPassword(cn.hutool.crypto.digest.BCrypt.hashpw(user.getPassword(), cn.hutool.crypto.digest.BCrypt.gensalt()));
        }
        userService.save(user);
        return Result.success();
    }

    @PutMapping
    @SaCheckPermission("user.update")
    public Result updata(@RequestBody User user){
        // 后台编辑资料时不允许通过此接口清空密码；需要重置密码时在管理员后台单独处理
        user.setPassword(null);
        user.setRegisterIp(null);
        user.setRegisterDevice(null);
        user.setBalance(null);
        userService.updateById(user);
        return  Result.success();
    }

    // 查询单个用户：本人或管理员可查，普通用户不能越权查看他人资料
    @GetMapping("/{id}")
    public Result getOne(@PathVariable long id){
        long currentUid = StpUtil.getLoginIdAsLong();
        if (currentUid != id && !StpUtil.hasPermission("user.get")) {
            return Result.error(403, "没有权限查看其他用户的信息", null);
        }
        return Result.success(userService.getById(id));
    }

    @GetMapping
    @SaCheckPermission("user.list")
    public Result list(){
        return  Result.success(userService.list());
    }

    @DeleteMapping("/{id}")
    @SaCheckPermission("user.delete")
    public Result delete(@PathVariable long id){
        userService.removeById(id);
        return Result.success();
    }

    /**
     * 用户分页（仅管理员）
     */
    @GetMapping("/page")
    @SaCheckPermission("user.list")
    public Result findPage(@RequestParam(defaultValue = "1") Integer pageNum,
                           @RequestParam(defaultValue = "10") Integer pageSize,
                           @RequestParam(defaultValue = "") String name) {

        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        if (name != null && !name.isEmpty()) {
            queryWrapper.like(User::getName, name.length() > 30 ? name.substring(0, 30) : name);
        }

        int pn = Math.max(1, pageNum);
        int ps = Math.min(100, Math.max(1, pageSize));
        return Result.success(userService.page(new Page<>(pn, ps), queryWrapper));
    }

    /**
     * 注册：{"username":"zhang","password":"123456","name":"昵称","email":"x@x.com","deviceId":"64位设备指纹"}
     * 限制：同一 IP 一个月内限 1 个、同一台设备一个月内限 1 个、用户总数最多 200 个、同 IP 每分钟最多尝试 5 次
     */
    @PostMapping("/register")
    public Result register(@RequestBody Map<String, String> body,
                           HttpServletRequest request,
                           HttpServletResponse response) {
        String ip = getClientIp(request);
        String cookieDid = getCookie(request, DEVICE_COOKIE);
        User user = userService.register(body.get("username"), body.get("password"), body.get("name"), body.get("email"),
                body.get("deviceId"), cookieDid, ip);

        // 注册成功后种下 HttpOnly 设备标识 Cookie（30 天），仅用于防批量注册识别设备，不用于登录鉴权
        Cookie cookie = new Cookie(DEVICE_COOKIE, user.getRegisterDevice());
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        cookie.setMaxAge(30 * 24 * 60 * 60);
        cookie.setAttribute("SameSite", "Lax");
        response.addCookie(cookie);

        return Result.success(user);
    }

    /**
     * 获取客户端真实 IP：默认直接用 TCP 连接对端地址（request.getRemoteAddr()），忽略客户端可随意伪造的 X-Forwarded-For。
     * 部署在 Nginx 反向代理之后并配置 app.trust-proxy=true 时才读取代理头。
     */
    String getClientIp(HttpServletRequest request) {
        String ip = null;
        if (trustProxy) {
            String xff = request.getHeader("X-Forwarded-For");
            if (xff != null && !xff.isBlank() && !"unknown".equalsIgnoreCase(xff)) {
                ip = xff.split(",")[0].trim();
            } else {
                String realIp = request.getHeader("X-Real-IP");
                if (realIp != null && !realIp.isBlank() && !"unknown".equalsIgnoreCase(realIp)) {
                    ip = realIp.trim();
                }
            }
        }
        if (ip == null || ip.isBlank()) {
            ip = request.getRemoteAddr();
        }
        if ("0:0:0:0:0:0:0:1".equals(ip) || "::1".equals(ip)) {
            return "127.0.0.1";
        }
        if (ip.startsWith("::ffff:")) {
            ip = ip.substring(7);
        }
        return ip;
    }

    private String getCookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie c : cookies) {
                if (name.equals(c.getName())) {
                    return c.getValue();
                }
            }
        }
        return null;
    }

    /**
     * 登录：{"username":"zhang","password":"123456"}，成功后返回 token（带 IP/账号双维度防爆破限流）
     */
    @PostMapping("/doLogin")
    public Result doLogin(@RequestBody Map<String, String> body, HttpServletRequest request) {
        String ip = getClientIp(request);
        User user = userService.login(body.get("username"), body.get("password"), ip);
        // 第1步，先登录上
        StpUtil.login(user.getId());
        // 第2步，获取 Token 相关参数
        cn.dev33.satoken.stp.SaTokenInfo tokenInfo = StpUtil.getTokenInfo();
        // 第3步，返回给前端（token + 用户信息）
        return Result.success(Map.of("tokenInfo", tokenInfo, "tokenName", StpUtil.getTokenName(), "user", user));
    }

    /**
     * 退出登录
     */
    @PostMapping("/logout")
    public Result logout() {
        StpUtil.logout();
        return Result.success();
    }

    /**
     * 当前登录状态
     */
    @GetMapping("/me")
    public Result me() {
        return Result.success(userService.me());
    }

    @RequestMapping("isLogin")
    public String isLogin() {
        return "当前会话是否登录：" + StpUtil.isLogin();
    }
}
