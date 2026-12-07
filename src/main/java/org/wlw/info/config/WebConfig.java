package org.wlw.info.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.wlw.info.interceptor.JwtAuthInterceptor;
import org.wlw.info.interceptor.OptionalJwtInterceptor;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final JwtAuthInterceptor jwtAuthInterceptor;
    private final OptionalJwtInterceptor optionalJwtInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 强制登录模块（信息披露导入、监管员审核接口均需登录，游客仅前端模拟示例）
        // 督办单接口：/api/supervise/template/** 被模板管理占用（游客可读），
        // 此处用具体路径接入强制登录，避免误伤模板模块
        registry.addInterceptor(jwtAuthInterceptor)
                .addPathPatterns("/api/system/**", "/api/auth/change-password", "/api/org/**",
                        "/api/disclosure/**", "/api/supervisor/**", "/api/engine/**", "/api/report/**",
                        "/api/supervise/create", "/api/supervise/list", "/api/supervise/org/**",
                        "/api/supervise/receive/**", "/api/supervise/finish/**", "/api/supervise/timeline/**");

        // 模板定义 / 规则配置 / 版本管理：游客可读，仅解析登录态填充 UserContext，
        // 写接口由各自 Controller 校验机构管理员权限
        registry.addInterceptor(optionalJwtInterceptor)
                .addPathPatterns("/api/supervise/**", "/api/check/**", "/api/version/**");
    }
}
