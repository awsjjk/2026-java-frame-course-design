package com.petcare.user.controller;

import com.petcare.common.annotation.RequireRole;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.result.PageResult;
import com.petcare.common.result.Result;
import com.petcare.user.model.entity.SysAuditLog;
import com.petcare.user.service.AuditLogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 系统操作审计日志查询控制器。
 * <p>
 * 仅允许系统管理员查看由 Spring AOP {@code @AuditLog} 自动采集落库的操作审计记录。
 */
@RestController
@RequestMapping("/api/audit-logs")
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    /**
     * 分页检索系统操作审计日志。
     *
     * @param module   业务模块筛选（可选，如 USER/CLINIC/BOARDING/FINANCE/COMMON）
     * @param status   执行状态筛选（可选，SUCCESS 或 FAIL）
     * @param keyword  模糊关键词（可选，匹配操作名称、用户名或请求路径）
     * @param pageNum  当前页码
     * @param pageSize 每页条数
     * @return 审计日志分页列表
     */
    @RequireRole({RoleCode.ADMIN})
    @GetMapping
    public Result<PageResult<SysAuditLog>> listAuditLogs(
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(auditLogService.listAuditLogs(module, status, keyword, pageNum, pageSize));
    }
}
