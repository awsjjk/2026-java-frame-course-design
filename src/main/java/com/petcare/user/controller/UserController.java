package com.petcare.user.controller;

import com.petcare.common.annotation.AuditLog;
import com.petcare.common.annotation.RequireRole;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.context.UserContext;
import com.petcare.common.result.PageResult;
import com.petcare.common.result.Result;
import com.petcare.user.model.dto.StaffCreateDTO;
import com.petcare.user.model.dto.UserBatchStatusDTO;
import com.petcare.user.model.dto.UserRoleUpdateDTO;
import com.petcare.user.model.dto.UserStatusDTO;
import com.petcare.user.model.entity.SysRole;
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

/**
 * 系统用户与角色管理控制器。
 * <p>
 * 提供员工建档、用户分页检索、医生列表、角色字典查询、用户启停以及角色分配接口。
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * 管理员创建院内员工账号接口。
     *
     * @param dto 员工信息与初始角色
     * @return 创建成功的用户脱敏信息
     */
    @RequireRole({RoleCode.ADMIN})
    @AuditLog(module = "USER", action = "创建员工账号")
    @PostMapping("/staff")
    public Result<UserSimpleVO> createStaff(@Validated @RequestBody StaffCreateDTO dto) {
        return Result.success(userService.createStaff(dto));
    }

    /**
     * 分页查询系统用户列表接口（支持按角色、关键词、状态筛选）。
     *
     * @param roleCode 角色编码（可选）
     * @param keyword  关键词（可选）
     * @param status   账号状态（可选）
     * @param pageNum  页码
     * @param pageSize 每页条数
     * @return 分页用户列表
     */
    @RequireRole({RoleCode.ADMIN, RoleCode.STAFF})
    @GetMapping
    public Result<PageResult<UserSimpleVO>> listUsers(
            @RequestParam(required = false) String roleCode,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String sortOrder,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(userService.listUsers(roleCode, keyword, status, sortBy, sortOrder, pageNum, pageSize));
    }

    /**
     * 查询活跃执业兽医列表接口（供挂号与排班选择）。
     *
     * @return 活跃医生列表
     */
    @GetMapping("/doctors")
    public Result<List<UserSimpleVO>> listDoctors() {
        return Result.success(userService.listDoctors());
    }

    /**
     * 查询系统角色字典列表接口（供管理员分配角色下拉选择）。
     *
     * @return 全部角色列表
     */
    @RequireRole({RoleCode.ADMIN})
    @GetMapping("/roles")
    public Result<List<SysRole>> listRoles() {
        return Result.success(userService.listRoles());
    }

    /**
     * 管理员修改用户账号启停状态接口。
     *
     * @param userId 目标用户 ID
     * @param dto    目标状态请求体
     * @return 空成功响应
     */
    @RequireRole({RoleCode.ADMIN})
    @AuditLog(module = "USER", action = "修改用户账号状态")
    @PutMapping("/{userId}/status")
    public Result<Void> updateStatus(@PathVariable Long userId,
                                     @Validated @RequestBody UserStatusDTO dto) {
        userService.updateUserStatus(userId, dto.getStatus());
        return Result.success();
    }

    /**
     * 管理员批量启用或禁用用户账号接口。
     *
     * @param dto 批量状态修改参数
     * @return 实际更新的账号数量
     */
    @RequireRole({RoleCode.ADMIN})
    @AuditLog(module = "USER", action = "批量修改用户账号状态")
    @PutMapping("/batch-status")
    public Result<Integer> batchUpdateStatus(@Validated @RequestBody UserBatchStatusDTO dto) {
        return Result.success(userService.batchUpdateUserStatus(dto, UserContext.getUserId()));
    }

    /**
     * 管理员分配或修改指定用户的系统角色接口。
     *
     * @param userId 目标用户 ID
     * @param dto    目标角色及可选医生擅长科室
     * @return 更新后的用户脱敏信息
     */
    @RequireRole({RoleCode.ADMIN})
    @AuditLog(module = "USER", action = "分配用户角色")
    @PutMapping("/{userId}/role")
    public Result<UserSimpleVO> updateRole(@PathVariable Long userId,
                                           @Validated @RequestBody UserRoleUpdateDTO dto) {
        return Result.success(userService.updateUserRole(userId, dto, UserContext.getUserId()));
    }
}
