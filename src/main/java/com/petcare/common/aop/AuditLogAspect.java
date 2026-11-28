package com.petcare.common.aop;

import com.petcare.common.annotation.AuditLog;
import com.petcare.common.context.UserContext;
import org.apache.log4j.Logger;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;

@Aspect
@Component
public class AuditLogAspect {

    private static final Logger AUDIT_LOGGER = Logger.getLogger(AuditLogAspect.class);

    @Around("@annotation(auditLog)")
    public Object around(ProceedingJoinPoint joinPoint, AuditLog auditLog) throws Throwable {
        long start = System.currentTimeMillis();
        String uri = "-";
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            HttpServletRequest request = attrs.getRequest();
            uri = request.getMethod() + " " + request.getRequestURI();
        }
        Long userId = UserContext.getUserId();
        String roleCode = UserContext.getRoleCode();

        try {
            Object result = joinPoint.proceed();
            long costMs = System.currentTimeMillis() - start;
            AUDIT_LOGGER.info(String.format(
                    "[AUDIT] module=%s action=%s userId=%s role=%s uri=%s status=SUCCESS costMs=%d",
                    auditLog.module(), auditLog.action(), userId, roleCode, uri, costMs));
            return result;
        } catch (Throwable ex) {
            long costMs = System.currentTimeMillis() - start;
            AUDIT_LOGGER.warn(String.format(
                    "[AUDIT] module=%s action=%s userId=%s role=%s uri=%s status=FAIL costMs=%d error=%s",
                    auditLog.module(), auditLog.action(), userId, roleCode, uri, costMs, ex.getMessage()));
            throw ex;
        }
    }
}
