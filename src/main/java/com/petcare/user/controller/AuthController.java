package com.petcare.user.controller;

import com.petcare.common.annotation.AuditLog;
import com.petcare.common.context.UserContext;
import com.petcare.common.result.Result;
import com.petcare.user.model.dto.LoginDTO;
import com.petcare.user.model.dto.RegisterDTO;
import com.petcare.user.model.vo.LoginVO;
import com.petcare.user.model.vo.UserSimpleVO;
import com.petcare.user.service.AuthService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

/**
 * 认证与会话控制器。
 * <p>
 * 提供宠主注册、统一登录、退出登录（JWT 失效）及当前登录态查询接口。
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final String BEARER_PREFIX = "Bearer ";

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * 宠主自助注册接口。
     *
     * @param dto 注册表单参数
     * @return 新创建的用户脱敏信息
     */
    @AuditLog(module = "USER", action = "宠主自助注册")
    @PostMapping("/register")
    public Result<UserSimpleVO> register(@Validated @RequestBody RegisterDTO dto) {
        return Result.success(authService.register(dto));
    }

    /**
     * 账号密码登录接口。
     *
     * @param dto 登录凭证
     * @return JWT 令牌与当前用户信息
     */
    @AuditLog(module = "USER", action = "用户登录")
    @PostMapping("/login")
    public Result<LoginVO> login(@Validated @RequestBody LoginDTO dto) {
        return Result.success(authService.login(dto));
    }

    /**
     * 退出登录接口，注销当前请求携带的 JWT 令牌。
     *
     * @param request HTTP 请求对象（用于提取 Authorization 请求头）
     * @return 空成功响应
     */
    @AuditLog(module = "USER", action = "用户退出登录")
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith(BEARER_PREFIX)) {
            String token = authHeader.substring(BEARER_PREFIX.length()).trim();
            authService.logout(token);
        }
        return Result.success();
    }

    /**
     * 获取当前登录用户详情接口。
     *
     * @return 当前用户脱敏信息
     */
    @GetMapping("/me")
    public Result<UserSimpleVO> me() {
        return Result.success(authService.me(UserContext.getUserId()));
    }
}
