package com.petcare.user.controller;

import com.petcare.common.annotation.RequireRole;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.result.Result;
import com.petcare.user.model.vo.AdminDashboardVO;
import com.petcare.user.service.AdminService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台系统数据管理中心控制器（仅系统管理员可访问）。
 */
@RestController
@RequestMapping("/api/admin")
@RequireRole({RoleCode.ADMIN})
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    /**
     * 获取后台系统数据总览看板指标（用户/角色分布、宠物/物种分布、免疫预警、审计日志统计）。
     *
     * @return 数据总览看板视图
     */
    @GetMapping("/dashboard")
    public Result<AdminDashboardVO> dashboard() {
        return Result.success(adminService.getDashboardOverview());
    }
}
