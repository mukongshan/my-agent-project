package org.backend.javabackend.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.backend.javabackend.util.TokenUtil;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 对需要登录的接口校验 JWT，并将 userId 放入 request 属性供 @CurrentUserId 使用。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String REQUEST_ATTR_USER_ID = "currentUserId";

    private final TokenUtil tokenUtil;

    public AuthInterceptor(TokenUtil tokenUtil) {
        this.tokenUtil = tokenUtil;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // CORS 预检请求不带凭证，必须放行，由 Spring CORS 配置返回 200
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String auth = request.getHeader("Authorization");
        String token = null;
        if (auth != null && auth.startsWith("Bearer ")) {
            token = auth.substring(7).trim();
        }
        String userId = tokenUtil.parseUserIdFromToken(token);
        if (userId != null) {
            request.setAttribute(REQUEST_ATTR_USER_ID, userId);
            return true;
        }
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":401,\"message\":\"未授权或登录已过期\",\"data\":null}");
        return false;
    }
}
