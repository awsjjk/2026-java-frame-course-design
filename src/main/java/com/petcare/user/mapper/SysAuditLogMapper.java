package com.petcare.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petcare.user.model.entity.SysAuditLog;
import org.apache.ibatis.annotations.Param;

/**
 * 系统操作审计日志 Mapper。
 */
public interface SysAuditLogMapper extends BaseMapper<SysAuditLog> {

    /**
     * 按模块、执行状态与关键词分页检索审计日志（按主键倒序）。
     *
     * @param page    MyBatis-Plus 分页对象
     * @param module  业务模块（可选）
     * @param status  执行状态 SUCCESS/FAIL（可选）
     * @param keyword 模糊关键词，匹配操作描述、用户名或请求路径（可选）
     * @return 审计日志分页结果
     */
    IPage<SysAuditLog> selectAuditLogPage(Page<SysAuditLog> page,
                                          @Param("module") String module,
                                          @Param("status") String status,
                                          @Param("keyword") String keyword);
}
