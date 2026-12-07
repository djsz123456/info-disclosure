package org.wlw.info.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 跨域配置：放行本地开发、Vercel 静态站点与 ngrok 公网域名。
 *
 * 说明：
 * 1. 前端 axios 开启了 withCredentials，因此不能用 allowedOrigins("*")，
 *    必须用 allowedOriginPatterns（由 Spring 回写真实 Origin）。
 * 2. Vercel / ngrok 的域名带随机后缀，使用通配子域，换地址无需改代码。
 * 3. 如仍有未覆盖的域名，可在 application.yml 的 cors.allowed-origins 中用逗号追加。
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    /** application.yml 中 cors.allowed-origins 追加的白名单（逗号分隔，支持通配） */
    @Value("${cors.allowed-origins:}")
    private String extraOrigins;

    private static final String[] DEFAULT_PATTERNS = {
            // 本地 Vite 开发 / 预览
            "http://localhost:5173",
            "http://127.0.0.1:5173",
            "http://localhost:4173",
            "http://127.0.0.1:4173",
            // Vercel（含 preview 部署的随机域名）
            "https://*.vercel.app",
            // ngrok 免费/付费域名
            "https://*.ngrok-free.app",
            "https://*.ngrok-free.dev",
            "https://*.ngrok.io",
            "https://*.ngrok.app",
            "https://*.ngrok.dev",
    };

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        List<String> patterns = new ArrayList<>(Arrays.asList(DEFAULT_PATTERNS));
        if (extraOrigins != null && !extraOrigins.isBlank()) {
            Arrays.stream(extraOrigins.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .forEach(patterns::add);
        }

        registry.addMapping("/**")
                .allowedOriginPatterns(patterns.toArray(new String[0]))
                .allowedMethods("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS")
                .allowedHeaders("*")
                // 导出 Excel / 报告时前端需要读取文件名
                .exposedHeaders("Content-Disposition")
                .allowCredentials(true)
                .maxAge(3600);
    }
}
