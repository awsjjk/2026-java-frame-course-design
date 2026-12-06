package com.cms.system.controller.api;

import com.cms.common.annotation.Log;
import com.cms.common.model.LoginUser;
import com.cms.common.result.Result;
import com.cms.common.util.SessionUtil;
import com.cms.system.dto.ChangePasswordDTO;
import com.cms.system.dto.LoginDTO;
import com.cms.system.dto.RegisterDTO;
import com.cms.system.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpSession;
import javax.validation.Valid;
import java.util.Collections;
import java.util.Map;

/**
 * 认证与账号安全 RESTful API 控制器
 */
@RestController
@RequestMapping("/api/auth")
public class AuthApiController {

    @Autowired
    private AuthService authService;

    /**
     * 新用户注册
     */
    @PostMapping("/register")
    @Log(module = "账号认证", action = "用户注册")
    public Result<Map<String, Long>> register(@Valid @RequestBody RegisterDTO dto) {
        Long userId = authService.register(dto);
        return Result.ok("注册成功，请登录", Collections.singletonMap("userId", userId));
    }

    /**
     * 用户登录
     */
    @PostMapping("/login")
    @Log(module = "账号认证", action = "用户登录")
    public Result<LoginUser> login(@Valid @RequestBody LoginDTO dto, HttpSession session) {
        LoginUser loginUser = authService.login(dto, session);
        return Result.ok("登录成功", loginUser);
    }

    /**
     * 退出登录
     */
    @PostMapping("/logout")
    @Log(module = "账号认证", action = "退出登录")
    public Result<Void> logout(HttpSession session) {
        authService.logout(session);
        return Result.ok("已安全退出", null);
    }

    /**
     * 获取当前登录用户信息
     */
    @GetMapping("/me")
    public Result<LoginUser> currentUser() {
        return Result.ok(SessionUtil.requireLoginUser());
    }

    /**
     * 修改当前用户密码（成功后强制重登）
     */
    @PutMapping("/password")
    @Log(module = "账号认证", action = "修改个人密码")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordDTO dto, HttpSession session) {
        authService.changePassword(dto, session);
        return Result.ok("密码修改成功，请重新登录", null);
    }
}
