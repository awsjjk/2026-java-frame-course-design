package com.cms.system.service;

import com.cms.common.result.PageResult;
import com.cms.system.entity.SysOperLog;

import java.time.LocalDateTime;

/**
 * 操作审计日志查询业务接口
 */
public interface SysOperLogService {

    /**
     * 分页检索操作审计日志
     */
    PageResult<SysOperLog> pageOperLogs(int pageNum, int pageSize,
                                        String operUser, String module, Integer status,
                                        LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 查看单条操作日志详情
     */
    SysOperLog getById(Long id);
}
