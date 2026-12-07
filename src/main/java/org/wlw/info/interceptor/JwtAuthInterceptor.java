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

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return writeError(response, 401, "未登录或登录已过期");
        }

        String token = authHeader.substring(7);
        try {
            DecodedJWT jwt = jwtUtil.parse(token);
            String username = jwt.getSubject();
            String role = jwt.getClaim("role").asString();
            Long institutionId = jwt.getClaim("institutionId").asLong();
            // 监管员等无机构归属时存的 0，还原为 null
            if (institutionId != null && institutionId == 0L) {
                institutionId = null;
            }

            // 用户管理(/api/system/**)仅监管员可访问；修改密码等登录态接口不限制角色
            if (request.getRequestURI().startsWith("/api/system/") && !"REGULATOR".equals(role)) {
                return writeError(response, 403, "无权限访问，仅监管员可操作");
            }

            UserContext.set(new LoginUser(username, role, institutionId));
            return true;
        } catch (Exception e) {
            return writeError(response, 401, "未登录或登录已过期");
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    private boolean writeError(HttpServletResponse response, int code, String msg) throws IOException {
        response.setStatus(code);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":" + code + ",\"msg\":\"" + msg + "\",\"data\":null}");
        return false;
    }
}
