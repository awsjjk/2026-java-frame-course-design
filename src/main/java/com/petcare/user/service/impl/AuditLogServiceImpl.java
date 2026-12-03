package com.petcare.user.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petcare.common.model.AuditLogRecord;
import com.petcare.common.result.PageResult;
import com.petcare.common.service.AuditLogPersistencePort;
import com.petcare.user.mapper.SysAuditLogMapper;
import com.petcare.user.model.entity.SysAuditLog;
import com.petcare.user.service.AuditLogService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 系统操作审计日志服务实现类。
 * <p>
 * 同时实现 {@link AuditLogPersistencePort}，供公共 AOP 切面在独立事务中落库操作审计记录，
 * 确保即便主业务抛出异常并回滚，失败审计记录仍可完整持久化。
 */
@Service
public class AuditLogServiceImpl implements AuditLogService, AuditLogPersistencePort {

    private final SysAuditLogMapper sysAuditLogMapper;

    public AuditLogServiceImpl(SysAuditLogMapper sysAuditLogMapper) {
        this.sysAuditLogMapper = sysAuditLogMapper;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void record(AuditLogRecord record) {
        SysAuditLog entity = new SysAuditLog();
        entity.setModule(record.getModule() == null ? "COMMON" : record.getModule());
        entity.setAction(record.getAction() == null ? "" : record.getAction());
        entity.setUserId(record.getUserId());
        entity.setUsername(record.getUsername() == null ? "" : record.getUsername());
        entity.setRoleCode(record.getRoleCode() == null ? "" : record.getRoleCode());
        entity.setRequestMethod(record.getRequestMethod() == null ? "" : record.getRequestMethod());
        entity.setRequestUri(record.getRequestUri() == null ? "" : record.getRequestUri());
        entity.setStatus(record.getStatus() == null ? "SUCCESS" : record.getStatus());
        entity.setErrorMessage(record.getErrorMessage() == null ? "" : record.getErrorMessage());
        entity.setCostMs(record.getCostMs() == null ? 0L : record.getCostMs());
        sysAuditLogMapper.insert(entity);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PageResult<SysAuditLog> listAuditLogs(String module, String status, String keyword, long pageNum, long pageSize) {
        Page<SysAuditLog> page = new Page<>(pageNum, pageSize);
        IPage<SysAuditLog> result = sysAuditLogMapper.selectAuditLogPage(page, module, status, keyword);
        return PageResult.of(result);
    }
}
