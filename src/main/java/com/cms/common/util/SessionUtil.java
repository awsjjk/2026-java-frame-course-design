package com.cms.common.util;

import com.cms.common.constant.CommonConstants;
import com.cms.common.exception.UnauthorizedException;
import com.cms.common.model.LoginUser;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

/**
 * 基于 RequestContextHolder 与 HttpSession 的当前用户上下文工具类
 */
public final class SessionUtil {

    private SessionUtil() {
    }

    /**
     * 获取当前线程绑定的 HttpServletRequest（异步或定时任务中返回 null）
     */
    public static HttpServletRequest getRequest() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attrs != null ? attrs.getRequest() : null;
    }

    /**
     * 获取当前登录用户，未登录返回 null
     */
    public static LoginUser getLoginUser() {
        return getLoginUser(getRequest());
    }

    /**
     * 从指定请求获取当前登录用户，未登录返回 null
     */
    public static LoginUser getLoginUser(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object obj = session.getAttribute(CommonConstants.SESSION_LOGIN_USER);
        return (obj instanceof LoginUser) ? (LoginUser) obj : null;
    }

    /**
     * 获取当前登录用户，未登录时抛出 401 UnauthorizedException
     */
    public static LoginUser requireLoginUser() {
        LoginUser user = getLoginUser();
        if (user == null) {
            throw new UnauthorizedException();
        }
        return user;
    }

    /**
     * 获取当前登录用户 ID，未登录返回 null
     */
    public static Long getCurrentUserId() {
        LoginUser user = getLoginUser();
        return user != null ? user.getUserId() : null;
    }

    /**
     * 获取当前登录用户名，无请求上下文（如定时任务）返回 "system"
     */
    public static String getCurrentUsernameOrSystem() {
        LoginUser user = getLoginUser();
        return user != null && user.getUsername() != null ? user.getUsername() : "system";
    }

    /**
     * 判断当前请求是否为 RESTful API 或 Ajax 异步请求
     */
    public static boolean isApiOrAjaxRequest(HttpServletRequest request) {
        if (request == null) {
            return false;
        }
        String uri = request.getRequestURI();
        String ctx = request.getContextPath();
        String path = (ctx != null && !ctx.isEmpty() && uri.startsWith(ctx)) ? uri.substring(ctx.length()) : uri;
        if (path.startsWith("/api/")) {
            return true;
        }
        String requestedWith = request.getHeader("X-Requested-With");
        if ("XMLHttpRequest".equalsIgnoreCase(requestedWith)) {
            return true;
        }
        String accept = request.getHeader("Accept");
        return accept != null && accept.contains("application/json");
    }
}
