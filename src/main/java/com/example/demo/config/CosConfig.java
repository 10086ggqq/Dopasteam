package com.example.demo.config;

import cn.dev33.satoken.fun.strategy.SaCorsHandleFunction;
import cn.dev33.satoken.router.SaHttpMethod;
import cn.dev33.satoken.router.SaRouter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.List;

/**
 * CORS 跨域处理配置（原类名为 CosConfig，仅负责跨域）
 * 安全整改：不再使用 Access-Control-Allow-Origin: * 通配，仅允许配置白名单中的来源。
 * 推荐生产环境用 Nginx 同源反向代理前端与 /api，此时跨域请求不会触发；如需前后端分域，通过
 * 环境变量 CORS_ALLOWED_ORIGINS 指定允许的域名（逗号分隔）。
 */
@Configuration
public class CosConfig {

    @Value("${app.cors-allowed-origins:http://localhost:5173,http://127.0.0.1:5173}")
    private String allowedOrigins;

    @Bean
    public SaCorsHandleFunction corsHandle() {
        return (req, res, sto) -> {
            String origin = req.getHeader("Origin");
            List<String> allowed = Arrays.stream(allowedOrigins.split(","))
                    .map(String::trim).filter(s -> !s.isEmpty()).toList();

            // 只在 Origin 精确匹配白名单时回写 CORS 头，否则不返回跨域许可
            if (origin != null && allowed.contains(origin)) {
                res.setHeader("Access-Control-Allow-Origin", origin)
                        .setHeader("Access-Control-Allow-Methods", "POST, GET, PUT, DELETE, OPTIONS")
                        .setHeader("Access-Control-Max-Age", "3600")
                        .setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization")
                        .setHeader("Vary", "Origin");
            }

            // 预检请求直接返回（未命中白名单的预检响应不含许可头，浏览器会自动拦截跨域请求）
            SaRouter.match(SaHttpMethod.OPTIONS)
                    .free(r -> {})
                    .back();
        };
    }
}
