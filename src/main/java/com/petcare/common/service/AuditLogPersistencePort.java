package com.petcare.common.service;

import com.petcare.common.model.AuditLogRecord;

/**
 * 审计日志持久化端口接口。
 * <p>
 * 由业务模块提供数据库落库实现，供 {@link com.petcare.common.aop.AuditLogAspect} 调用。
 */
public interface AuditLogPersistencePort {

    /**
     * 将单条审计日志持久化到数据库。
     *
     * @param record 审计日志记录
     */
    void record(AuditLogRecord record);
}
