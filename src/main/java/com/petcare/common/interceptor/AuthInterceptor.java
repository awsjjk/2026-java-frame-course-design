package com.petcare.common.interceptor;

import com.petcare.common.constant.BizCode;
import com.petcare.common.context.UserContext;
import com.petcare.common.exception.BizException;
import com.petcare.common.util.JwtUtil;
import com.petcare.common.util.TokenBlacklist;
import io.jsonwebtoken.Claims;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * JWT 认证拦截器。
 * <p>
 * 负责解析请求头中的 Bearer Token、校验是否已退出登录（黑名单），并将当前用户信息写入 {@link UserContext}。
 * 接口级的细粒度角色权限校验由 Spring AOP 切面 {@link com.petcare.common.aop.RequireRoleAspect} 统一负责。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private static final String BEARER_PREFIX = "Bearer ";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            throw new BizException(BizCode.UNAUTHORIZED, "未登录或 Token 已过期");
        }
        String token = authHeader.substring(BEARER_PREFIX.length()).trim();
        if (TokenBlacklist.isBlacklisted(token)) {
            throw new BizException(BizCode.UNAUTHORIZED, "登录已退出，请重新登录");
        }
        Claims claims;
        try {
            claims = JwtUtil.parseClaims(token);
        } catch (Exception ex) {
            throw new BizException(BizCode.UNAUTHORIZED, "未登录或 Token 已过期");
        }

        Number userIdNum = claims.get("userId", Number.class);
        String username = claims.get("username", String.class);
        String roleCode = claims.get("roleCode", String.class);
        if (userIdNum == null || roleCode == null) {
            throw new BizException(BizCode.UNAUTHORIZED, "Token 载荷无效");
        }

        UserContext.set(new UserContext.LoginUser(userIdNum.longValue(), username, roleCode));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }
}
