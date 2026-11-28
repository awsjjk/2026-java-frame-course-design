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

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @AuditLog(module = "USER", action = "宠主自助注册")
    @PostMapping("/register")
    public Result<UserSimpleVO> register(@Validated @RequestBody RegisterDTO dto) {
        return Result.success(authService.register(dto));
    }

    @PostMapping("/login")
    public Result<LoginVO> login(@Validated @RequestBody LoginDTO dto) {
        return Result.success(authService.login(dto));
    }

    @GetMapping("/me")
    public Result<UserSimpleVO> me() {
        return Result.success(authService.me(UserContext.getUserId()));
    }
}
