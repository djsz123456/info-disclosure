package org.wlw.info.interceptor;

import com.auth0.jwt.interfaces.DecodedJWT;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.wlw.info.common.LoginUser;
import org.wlw.info.common.UserContext;
import org.wlw.info.util.JwtUtil;

/**
 * 可选登录态拦截器：仅解析 token 填充 UserContext，不强制登录。
 *
 * <p>用于「游客可读、写接口需登录且需机构管理员」的模块（如模板定义 /api/supervise/**）。
 * 缺失或无效 token 时按游客处理（UserContext 为 null），由 Controller 做角色校验，
 * 未登录访问写接口返回 401，非机构管理员返回 403。</p>
 */
@Component
@RequiredArgsConstructor
public class OptionalJwtInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        LoginUser loginUser = null;
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                DecodedJWT jwt = jwtUtil.parse(authHeader.substring(7));
                Long institutionId = jwt.getClaim("institutionId").asLong();
                // 监管员无机构归属时存的 0，还原为 null
                if (institutionId != null && institutionId == 0L) {
                    institutionId = null;
                }
                loginUser = new LoginUser(jwt.getSubject(), jwt.getClaim("role").asString(), institutionId);
            } catch (Exception ignored) {
                // token 无效/过期：按游客处理，写接口会因 UserContext 为 null 返回 401
                loginUser = null;
            }
        }
        UserContext.set(loginUser);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }
}
