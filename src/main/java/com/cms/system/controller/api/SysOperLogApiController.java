package com.cms.system.controller.api;

import com.cms.common.annotation.RequiresPerm;
import com.cms.common.exception.BusinessException;
import com.cms.common.result.PageResult;
import com.cms.common.result.Result;
import com.cms.system.entity.SysOperLog;
import com.cms.system.service.SysOperLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * 操作审计日志 RESTful API 控制器
 */
@RestController
@RequestMapping("/api/admin/operlogs")
public class SysOperLogApiController {

    private static final DateTimeFormatter FMT_DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter FMT_ISO_LOCAL = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
    private static final DateTimeFormatter FMT_ISO_SEC = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    private static final DateTimeFormatter FMT_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Autowired
    private SysOperLogService sysOperLogService;

    @GetMapping
    @RequiresPerm("sys:log:list")
    public Result<PageResult<SysOperLog>> pageOperLogs(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "15") int pageSize,
            @RequestParam(required = false) String operUser,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {
        LocalDateTime start = parseDateTime(startTime, false);
        LocalDateTime end = parseDateTime(endTime, true);
        return Result.ok(sysOperLogService.pageOperLogs(pageNum, pageSize, operUser, module, status, start, end));
    }

    @GetMapping("/{id}")
    @RequiresPerm("sys:log:list")
    public Result<SysOperLog> getOperLog(@PathVariable Long id) {
        return Result.ok(sysOperLogService.getById(id));
    }

    private LocalDateTime parseDateTime(String text, boolean endOfDay) {
        if (!StringUtils.hasText(text)) {
            return null;
        }
        String trimmed = text.trim();
        try {
            if (trimmed.length() == 10) {
                LocalDate date = LocalDate.parse(trimmed, FMT_DATE);
                return endOfDay ? LocalDateTime.of(date, LocalTime.of(23, 59, 59)) : date.atStartOfDay();
            }
            if (trimmed.contains("T")) {
                if (trimmed.length() == 16) {
                    return LocalDateTime.parse(trimmed, FMT_ISO_LOCAL);
                }
                return LocalDateTime.parse(trimmed, FMT_ISO_SEC);
            }
            return LocalDateTime.parse(trimmed, FMT_DATE_TIME);
        } catch (DateTimeParseException e) {
            throw new BusinessException("时间格式不正确，支持 yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss");
        }
    }
}
