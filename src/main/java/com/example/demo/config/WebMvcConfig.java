package com.example.demo.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 把本地 asset 目录映射为静态资源：/asset/**（游戏图片由后端直接提供给前端）
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    // application-*.yml 中的 app.asset-path；未配置时使用项目下的 asset 目录
    @Value("${app.asset-path:./asset}")
    private String assetPath;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 必须以 / 结尾才能按目录映射
        if (!assetPath.endsWith("/")) {
            assetPath = assetPath + "/";
        }
        registry.addResourceHandler("/asset/**")
                .addResourceLocations("file:" + assetPath)
                .setCachePeriod(86400);
    }
}
