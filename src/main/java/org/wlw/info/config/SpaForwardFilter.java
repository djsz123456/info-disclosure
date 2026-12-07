package org.wlw.info.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 前后端合并部署用的 SPA 回退过滤器。
 *
 * 场景：把 info-vue/dist 放进 src/main/resources/static，由 Spring Boot 同时提供页面和接口，
 * 本机或 ngrok 一个地址就能打开整个系统（同域，不需要跨域配置）。
 *
 * 前端是 history 路由，直接访问 /login、/system/user 这类地址时后端没有对应资源，
 * 原始实现会抛 NoResourceFoundException，被 GlobalExceptionHandler 统一转成
 * {"code":500,"msg":"服务器内部错误"} 的 JSON，页面就白了。
 *
 * 这里在最前面拦一道：GET 且不是 /api 接口、不带文件后缀的请求，直接 forward 到 index.html，
 * 交给 Vue Router 处理。接口 404 仍然按原来的 JSON 返回。
 */
@Component
public class SpaForwardFilter extends OncePerRequestFilter {

    private static final String API_PREFIX = "/api";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        String uri = request.getRequestURI().substring(request.getContextPath().length());

        boolean isPageRequest = "GET".equalsIgnoreCase(request.getMethod())
                && !uri.startsWith(API_PREFIX)
                // 带后缀的是静态资源（js/css/png/ico），交给默认的资源处理
                && !uri.contains(".")
                // 根路径由 Spring Boot 的 welcome page 直接给 index.html
                && !"/".equals(uri);

        if (isPageRequest) {
            request.getRequestDispatcher("/index.html").forward(request, response);
            return;
        }

        chain.doFilter(request, response);
    }
}
