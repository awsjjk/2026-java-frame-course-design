package com.cms.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cms.system.entity.SysOperLog;

/**
 * 操作审计日志 Mapper（供公共 AOP OperLogAspect 直接写入，也供模块一分页查询）
 */
public interface SysOperLogMapper extends BaseMapper<SysOperLog> {
}
