package org.wlw.info.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.autoconfigure.web.servlet.error.ErrorViewResolver;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.ModelAndView;

import java.util.Map;

/**
 * 让后端顺带托管前端（把 info-vue/dist 放进 src/main/resources/static）。
 *
 * 用途：本机/ngrok 单一地址即可打开整个系统，页面和接口同域，不依赖 Vercel，也不用处理跨域。
 * 前端是 history 模式路由，直接访问 /login、/system/user 这类地址时后端没有对应资源，
 * 这里把非接口、非静态资源的 404 回退到 index.html，交给 Vue Router 处理。
 */
@Component
public class SpaForwardConfig implements ErrorViewResolver {

    @Override
    public ModelAndView resolveErrorView(HttpServletRequest request, HttpStatus status, Map<String, Object> model) {
        String uri = request.getRequestURI();
        // 接口的 404 保持原样，避免把 JSON 请求也回成 index.html
        if (status == HttpStatus.NOT_FOUND
                && !uri.startsWith("/api")
                // 带后缀的静态资源也保持原样（js/css/图片/ico）
                && !uri.contains(".")) {
            return new ModelAndView("forward:/index.html");
        }
        return null;
    }
}
