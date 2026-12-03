package com.petcare.user.service;

import com.petcare.common.result.PageResult;
import com.petcare.user.model.entity.SysAuditLog;

/**
 * 系统操作审计日志查询服务接口。
 */
public interface AuditLogService {

    /**
     * 按模块、执行状态与关键词分页查询操作审计日志。
     *
     * @param module   业务模块（可选，如 USER/CLINIC/BOARDING/FINANCE/COMMON）
     * @param status   执行状态（可选，SUCCESS 或 FAIL）
     * @param keyword  模糊搜索关键词（可选，匹配操作名称、操作人账号、请求路径）
     * @param pageNum  当前页码
     * @param pageSize 每页条数
     * @return 审计日志分页结果
     */
    PageResult<SysAuditLog> listAuditLogs(String module, String status, String keyword, long pageNum, long pageSize);
}
