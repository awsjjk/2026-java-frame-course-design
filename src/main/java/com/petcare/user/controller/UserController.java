package com.petcare.user.controller;

import com.petcare.common.annotation.AuditLog;
import com.petcare.common.annotation.RequireRole;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.result.PageResult;
import com.petcare.common.result.Result;
import com.petcare.user.model.dto.StaffCreateDTO;
import com.petcare.user.model.dto.UserStatusDTO;
import com.petcare.user.model.vo.UserSimpleVO;
import com.petcare.user.service.UserService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @RequireRole({RoleCode.ADMIN})
    @AuditLog(module = "USER", action = "创建员工账号")
    @PostMapping("/staff")
    public Result<UserSimpleVO> createStaff(@Validated @RequestBody StaffCreateDTO dto) {
        return Result.success(userService.createStaff(dto));
    }

    @RequireRole({RoleCode.ADMIN, RoleCode.STAFF})
    @GetMapping
    public Result<PageResult<UserSimpleVO>> listUsers(
            @RequestParam(required = false) String roleCode,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(userService.listUsers(roleCode, keyword, status, pageNum, pageSize));
    }

    @GetMapping("/doctors")
    public Result<List<UserSimpleVO>> listDoctors() {
        return Result.success(userService.listDoctors());
    }

    @RequireRole({RoleCode.ADMIN})
    @AuditLog(module = "USER", action = "修改用户账号状态")
    @PutMapping("/{userId}/status")
    public Result<Void> updateStatus(@PathVariable Long userId,
                                     @Validated @RequestBody UserStatusDTO dto) {
        userService.updateUserStatus(userId, dto.getStatus());
        return Result.success();
    }
}
