package com.cms.common.interceptor;

import com.cms.common.constant.ResultCode;
import com.cms.common.model.LoginUser;
import com.cms.common.result.Result;
import com.cms.common.util.SessionUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;

/**
 * 后台登录态校验拦截器
 * 拦截 /admin/** 与 /api/admin/** 请求：
 * - 未登录且为 API / Ajax 请求：直接返回 401 JSON
 * - 未登录且为页面请求：重定向至 /admin/login
 */
@Component("loginInterceptor")
public class LoginInterceptor implements HandlerInterceptor {

    @Autowired(required = false)
    private ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        LoginUser loginUser = SessionUtil.getLoginUser(request);
        if (loginUser != null) {
            return true;
        }

        if (SessionUtil.isApiOrAjaxRequest(request)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8");
            ObjectMapper mapper = this.objectMapper != null ? this.objectMapper : new ObjectMapper();
            response.getWriter().write(mapper.writeValueAsString(Result.fail(ResultCode.UNAUTHORIZED)));
            response.getWriter().flush();
            return false;
        }

        response.sendRedirect(request.getContextPath() + "/admin/login");
        return false;
    }
}
