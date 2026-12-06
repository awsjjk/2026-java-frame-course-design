package com.cms.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cms.common.constant.ResultCode;
import com.cms.common.exception.BusinessException;
import com.cms.common.result.PageResult;
import com.cms.system.entity.SysOperLog;
import com.cms.system.mapper.SysOperLogMapper;
import com.cms.system.service.SysOperLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * 操作审计日志查询业务实现
 */
@Service
public class SysOperLogServiceImpl implements SysOperLogService {

    @Autowired
    private SysOperLogMapper sysOperLogMapper;

    @Override
    public PageResult<SysOperLog> pageOperLogs(int pageNum, int pageSize,
                                               String operUser, String module, Integer status,
                                               LocalDateTime startTime, LocalDateTime endTime) {
        Page<SysOperLog> page = new Page<>(Math.max(1, pageNum), Math.min(100, Math.max(1, pageSize)));
        LambdaQueryWrapper<SysOperLog> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(operUser)) {
            wrapper.like(SysOperLog::getOperUser, operUser.trim());
        }
        if (StringUtils.hasText(module)) {
            wrapper.like(SysOperLog::getModule, module.trim());
        }
        if (status != null) {
            wrapper.eq(SysOperLog::getStatus, status);
        }
        if (startTime != null) {
            wrapper.ge(SysOperLog::getCreateTime, startTime);
        }
        if (endTime != null) {
            wrapper.le(SysOperLog::getCreateTime, endTime);
        }
        wrapper.orderByDesc(SysOperLog::getCreateTime).orderByDesc(SysOperLog::getId);

        Page<SysOperLog> resultPage = sysOperLogMapper.selectPage(page, wrapper);
        return PageResult.of(resultPage);
    }

    @Override
    public SysOperLog getById(Long id) {
        SysOperLog operLog = sysOperLogMapper.selectById(id);
        if (operLog == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "操作日志不存在");
        }
        return operLog;
    }
}
