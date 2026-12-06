package com.cms.system.controller.api;

import com.cms.common.annotation.Log;
import com.cms.common.annotation.RequiresPerm;
import com.cms.common.result.PageResult;
import com.cms.common.result.Result;
import com.cms.system.dto.ResetPasswordDTO;
import com.cms.system.dto.UserCreateDTO;
import com.cms.system.dto.UserRoleAssignDTO;
import com.cms.system.dto.UserStatusDTO;
import com.cms.system.dto.UserUpdateDTO;
import com.cms.system.service.SysUserService;
import com.cms.system.vo.UserVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.Collections;
import java.util.Map;

/**
 * 系统用户管理 RESTful API 控制器
 */
@RestController
@RequestMapping("/api/admin/users")
public class SysUserApiController {

    @Autowired
    private SysUserService sysUserService;

    @GetMapping
    @RequiresPerm("sys:user:list")
    public Result<PageResult<UserVO>> pageUsers(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String deptName,
            @RequestParam(required = false) Integer status) {
        return Result.ok(sysUserService.pageUsers(pageNum, pageSize, username, deptName, status));
    }

    @GetMapping("/{id}")
    @RequiresPerm("sys:user:list")
    public Result<UserVO> getUser(@PathVariable Long id) {
        return Result.ok(sysUserService.getUserDetail(id));
    }

    @PostMapping
    @RequiresPerm("sys:user:manage")
    @Log(module = "用户管理", action = "新增用户")
    public Result<Map<String, Long>> createUser(@Valid @RequestBody UserCreateDTO dto) {
        Long id = sysUserService.createUser(dto);
        return Result.ok("用户创建成功", Collections.singletonMap("id", id));
    }

    @PutMapping("/{id}")
    @RequiresPerm("sys:user:manage")
    @Log(module = "用户管理", action = "编辑用户")
    public Result<Void> updateUser(@PathVariable Long id, @Valid @RequestBody UserUpdateDTO dto) {
        sysUserService.updateUser(id, dto);
        return Result.ok("用户信息已更新", null);
    }

    @PutMapping("/{id}/status")
    @RequiresPerm("sys:user:manage")
    @Log(module = "用户管理", action = "切换用户状态")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody UserStatusDTO dto) {
        sysUserService.updateStatus(id, dto.getStatus());
        return Result.ok(dto.getStatus() == 1 ? "账号已启用" : "账号已禁用", null);
    }

    @PutMapping("/{id}/reset-password")
    @RequiresPerm("sys:user:manage")
    @Log(module = "用户管理", action = "重置用户密码")
    public Result<Void> resetPassword(@PathVariable Long id, @Valid @RequestBody ResetPasswordDTO dto) {
        sysUserService.resetPassword(id, dto.getNewPassword());
        return Result.ok("密码已重置", null);
    }

    @PutMapping("/{id}/roles")
    @RequiresPerm("sys:user:manage")
    @Log(module = "用户管理", action = "分配用户角色")
    public Result<Void> assignRoles(@PathVariable Long id, @Valid @RequestBody UserRoleAssignDTO dto) {
        sysUserService.assignRoles(id, dto.getRoleIds());
        return Result.ok("角色分配成功", null);
    }

    @DeleteMapping("/{id}")
    @RequiresPerm("sys:user:manage")
    @Log(module = "用户管理", action = "删除用户")
    public Result<Void> deleteUser(@PathVariable Long id) {
        sysUserService.deleteUser(id);
        return Result.ok("用户已删除", null);
    }
}
