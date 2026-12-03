package com.petcare.common.aop;

import com.petcare.common.annotation.AuditLog;
import com.petcare.common.context.UserContext;
import com.petcare.common.model.AuditLogRecord;
import com.petcare.common.service.AuditLogPersistencePort;
import org.apache.log4j.Logger;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;

/**
 * 基于 Spring AOP 的系统操作审计日志切面。
 * <p>
 * 环绕拦截标注了 {@link AuditLog} 的 Controller 方法，记录操作人、角色、请求方式与路径、
 * 执行结果、失败摘要及接口耗时，同步输出 Log4j 日志并持久化到 {@code sys_audit_log} 表。
 * 执行顺序设为 {@code @Order(1)}，位于 {@link RequireRoleAspect} 外层。
 */
@Aspect
@Component
@Order(1)
public class AuditLogAspect {

    private static final Logger AUDIT_LOGGER = Logger.getLogger(AuditLogAspect.class);
    private static final int MAX_ERROR_LEN = 500;

    @Autowired(required = false)
    private AuditLogPersistencePort persistencePort;

    /**
     * 环绕通知：采集请求上下文与耗时并落库审计日志。
     *
     * @param joinPoint 切点上下文
     * @param auditLog  方法上的审计日志注解
     * @return 目标方法返回值
     * @throws Throwable 目标方法抛出的原始异常
     */
    @Around("@annotation(auditLog)")
    public Object around(ProceedingJoinPoint joinPoint, AuditLog auditLog) throws Throwable {
        long start = System.currentTimeMillis();
        String method = "";
        String uri = "-";
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            HttpServletRequest request = attrs.getRequest();
            method = request.getMethod() == null ? "" : request.getMethod();
            uri = request.getRequestURI() == null ? "-" : request.getRequestURI();
        }
        UserContext.LoginUser loginUser = UserContext.get();
        Long userId = loginUser != null ? loginUser.getUserId() : null;
        String username = loginUser != null && loginUser.getUsername() != null ? loginUser.getUsername() : "";
        String roleCode = loginUser != null && loginUser.getRoleCode() != null ? loginUser.getRoleCode() : "";

        try {
            Object result = joinPoint.proceed();
            long costMs = System.currentTimeMillis() - start;
            AUDIT_LOGGER.info(String.format(
                    "[AUDIT] module=%s action=%s userId=%s role=%s uri=%s %s status=SUCCESS costMs=%d",
                    auditLog.module(), auditLog.action(), userId, roleCode, method, uri, costMs));
            persistQuietly(auditLog, userId, username, roleCode, method, uri, "SUCCESS", "", costMs);
            return result;
        } catch (Throwable ex) {
            long costMs = System.currentTimeMillis() - start;
            String errMsg = truncateError(ex.getMessage());
            AUDIT_LOGGER.warn(String.format(
                    "[AUDIT] module=%s action=%s userId=%s role=%s uri=%s %s status=FAIL costMs=%d error=%s",
                    auditLog.module(), auditLog.action(), userId, roleCode, method, uri, costMs, errMsg));
            persistQuietly(auditLog, userId, username, roleCode, method, uri, "FAIL", errMsg, costMs);
            throw ex;
        }
    }

    private void persistQuietly(AuditLog auditLog, Long userId, String username, String roleCode,
                                String method, String uri, String status, String errorMessage, long costMs) {
        if (persistencePort == null) {
            return;
        }
        try {
            AuditLogRecord record = new AuditLogRecord();
            record.setModule(auditLog.module());
            record.setAction(auditLog.action());
            record.setUserId(userId);
            record.setUsername(username);
            record.setRoleCode(roleCode);
            record.setRequestMethod(method);
            record.setRequestUri(uri);
            record.setStatus(status);
            record.setErrorMessage(errorMessage);
            record.setCostMs(costMs);
            persistencePort.record(record);
        } catch (Exception ex) {
            AUDIT_LOGGER.warn("Persist sys_audit_log failed (degraded to log4j only): " + ex.getMessage());
        }
    }

    private String truncateError(String message) {
        if (message == null) {
            return "";
        }
        return message.length() <= MAX_ERROR_LEN ? message : message.substring(0, MAX_ERROR_LEN);
    }
}
