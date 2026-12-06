package com.cms.common.aspect;

import com.cms.common.annotation.Log;
import com.cms.system.entity.SysOperLog;
import com.cms.common.util.IpUtil;
import com.cms.common.util.SessionUtil;
import com.cms.system.mapper.SysOperLogMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.validation.BindingResult;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Spring AOP 操作审计日志切面
 * 环绕拦截标注了 {@link Log} 的方法，自动记录操作人、模块、动作、脱敏请求参数、IP、耗时与结果，写入 sys_oper_log。
 */
@Aspect
@Order(2)
@Component
public class OperLogAspect {

    private static final Logger log = LoggerFactory.getLogger(OperLogAspect.class);

    /** 敏感字段脱敏正则（屏蔽 password / oldPassword / newPassword / confirmPassword） */
    private static final Pattern SENSITIVE_FIELD_PATTERN = Pattern.compile(
            "(\"(?:password|oldPassword|newPassword|confirmPassword|pwd)\"\\s*:\\s*\")([^\"]*)(\")",
            Pattern.CASE_INSENSITIVE
    );

    private static final int MAX_PARAM_LENGTH = 2000;
    private static final int MAX_ERROR_LENGTH = 480;

    @Autowired(required = false)
    private SysOperLogMapper sysOperLogMapper;

    @Autowired(required = false)
    private ObjectMapper objectMapper;

    @Around("@annotation(operLogAnno)")
    public Object around(ProceedingJoinPoint joinPoint, Log operLogAnno) throws Throwable {
        long startTime = System.currentTimeMillis();
        HttpServletRequest request = SessionUtil.getRequest();

        SysOperLog record = new SysOperLog();
        record.setModule(operLogAnno.module());
        record.setAction(operLogAnno.action());
        record.setOperUser(SessionUtil.getCurrentUsernameOrSystem());
        record.setOperIp(IpUtil.getClientIp(request));
        if (request != null) {
            record.setReqUrl(request.getRequestURI());
            record.setReqMethod(request.getMethod());
        }
        record.setReqParam(serializeAndMaskArgs(joinPoint.getArgs()));
        record.setCreateTime(LocalDateTime.now());

        try {
            Object result = joinPoint.proceed();
            record.setStatus(1);
            // 登录接口成功后再次刷新操作人（登录前 Session 尚无用户）
            if ("system".equals(record.getOperUser())) {
                record.setOperUser(SessionUtil.getCurrentUsernameOrSystem());
            }
            return result;
        } catch (Throwable ex) {
            record.setStatus(0);
            String errMsg = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            record.setErrorMsg(errMsg.length() > MAX_ERROR_LENGTH ? errMsg.substring(0, MAX_ERROR_LENGTH) : errMsg);
            throw ex;
        } finally {
            record.setCostTime(System.currentTimeMillis() - startTime);
            persistOperLog(record);
        }
    }

    private void persistOperLog(SysOperLog record) {
        try {
            if (sysOperLogMapper != null) {
                sysOperLogMapper.insert(record);
            } else {
                log.info("[OperLog] module={}, action={}, user={}, status={}, cost={}ms",
                        record.getModule(), record.getAction(), record.getOperUser(),
                        record.getStatus(), record.getCostTime());
            }
        } catch (Exception e) {
            log.error("写入操作审计日志失败，已忽略以免影响主业务", e);
        }
    }

    private String serializeAndMaskArgs(Object[] args) {
        if (args == null || args.length == 0) {
            return "";
        }
        List<Object> safeArgs = new ArrayList<>();
        for (Object arg : args) {
            if (arg == null
                    || arg instanceof HttpServletRequest
                    || arg instanceof HttpServletResponse
                    || arg instanceof HttpSession
                    || arg instanceof BindingResult) {
                continue;
            }
            if (arg instanceof MultipartFile) {
                MultipartFile file = (MultipartFile) arg;
                safeArgs.add("[MultipartFile:" + file.getOriginalFilename() + ", size=" + file.getSize() + "]");
                continue;
            }
            safeArgs.add(arg);
        }
        try {
            ObjectMapper mapper = this.objectMapper != null ? this.objectMapper : new ObjectMapper();
            String json = mapper.writeValueAsString(safeArgs);
            String masked = SENSITIVE_FIELD_PATTERN.matcher(json).replaceAll("$1******$3");
            return masked.length() > MAX_PARAM_LENGTH ? masked.substring(0, MAX_PARAM_LENGTH) + "..." : masked;
        } catch (Exception e) {
            return "[参数序列化省略]";
        }
    }
}
