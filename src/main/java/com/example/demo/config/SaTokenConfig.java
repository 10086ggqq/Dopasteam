package com.example.demo.config;


import cn.dev33.satoken.context.SaHolder;
import cn.dev33.satoken.filter.SaServletFilter;
import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import cn.hutool.json.JSONUtil;
import com.example.demo.common.Result;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;


@Configuration
public class SaTokenConfig implements WebMvcConfigurer {
    /**
     * 注册 [Sa-Token全局过滤器]
     */
    @Bean
    public SaServletFilter getSaServletFilter() {
        return new SaServletFilter()

                // 指定 拦截路由 与 放行路由
                .addInclude("/**").addExclude("/favicon.ico")    /* 排除掉 /favicon.ico */

                // 认证函数: 每次请求执行
                .setAuth(obj -> {
                    System.out.println("---------- 进入Sa-Token全局认证 -----------");

                    // 登录认证 -- 拦截所有路由，并排除以下路由用于开放访问：
                    //   /user/doLogin /user/register /user/me  登录、注册、获取当前登录状态
                    //   /asset/**                              游戏图片静态资源
                    //   /game/**                               游戏浏览（游客也可逛商店）
                    SaRouter.match("/**")
                            .notMatch("/user/doLogin", "/user/register", "/user/me", "/asset/**", "/game/**")
                            .check(r -> StpUtil.checkLogin());

                    // 更多拦截处理方式，请参考“路由拦截式鉴权”章节 */
                })

                // 异常处理函数：每次认证函数发生异常时执行此函数
                .setError(e -> {
                    // 设置响应头
                    SaHolder.getResponse().setHeader("Content-Type", "application/json;charset=UTF-8");
                    // 未登录返回 401，前端据此跳转登录页
                    if (e instanceof cn.dev33.satoken.exception.NotLoginException) {
                        return JSONUtil.toJsonStr(Result.error(401, "未登录或登录已过期", null));
                    }
                    if (e instanceof cn.dev33.satoken.exception.NotPermissionException) {
                        return JSONUtil.toJsonStr(Result.error(403, "没有访问权限", null));
                    }
                    // 使用封装的 JSON 工具类转换数据格式
                    return JSONUtil.toJsonStr( Result.error(e.getMessage()) );
                })

                // 前置函数：在每次认证函数之前执行（BeforeAuth 不受 includeList 与 excludeList 的限制，所有请求都会进入）
                .setBeforeAuth(r -> {
                    // ---------- 设置一些安全响应头 ----------
                    SaHolder.getResponse()
                            // 不暴露后端框架名称
                            .setServer("web-server")
                            // 防止被恶意网站 iframe 嵌套（点击劫持）
                            .setHeader("X-Frame-Options", "SAMEORIGIN")
                            // 启用浏览器默认XSS防护
                            .setHeader("X-XSS-Protection", "1; mode=block")
                            // 禁止浏览器内容嗅探（MIME sniffing）
                            .setHeader("X-Content-Type-Options", "nosniff")
                            // 控制跨站 Referer 泄露
                            .setHeader("Referrer-Policy", "strict-origin-when-cross-origin")
                            // 禁止跨域策略文件
                            .setHeader("X-Permitted-Cross-Domain-Policies", "none")
                    ;
                })
                ;
    }
    // 注册 Sa-Token 拦截器，打开注解式鉴权功能
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 注册 Sa-Token 拦截器，打开注解式鉴权功能
        registry.addInterceptor(new SaInterceptor()).addPathPatterns("/**");
    }

}
