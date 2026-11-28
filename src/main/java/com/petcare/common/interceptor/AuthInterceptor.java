package com.petcare.common.interceptor;

import com.petcare.common.annotation.RequireRole;
import com.petcare.common.constant.BizCode;
import com.petcare.common.context.UserContext;
import com.petcare.common.exception.BizException;
import com.petcare.common.util.JwtUtil;
import io.jsonwebtoken.Claims;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Arrays;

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

        if (handler instanceof HandlerMethod) {
            HandlerMethod hm = (HandlerMethod) handler;
            RequireRole requireRole = hm.getMethodAnnotation(RequireRole.class);
            if (requireRole == null) {
                requireRole = hm.getBeanType().getAnnotation(RequireRole.class);
            }
            if (requireRole != null) {
                boolean allowed = Arrays.asList(requireRole.value()).contains(roleCode);
                if (!allowed) {
                    throw new BizException(BizCode.FORBIDDEN, "无权限访问该接口");
                }
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }
}
