package com.petcare.common.aop;

import com.petcare.common.annotation.RequireRole;
import com.petcare.common.constant.BizCode;
import com.petcare.common.context.UserContext;
import com.petcare.common.exception.BizException;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.Arrays;

/**
 * 基于 Spring AOP 的细粒度接口角色权限校验切面。
 * <p>
 * 拦截标注了 {@link RequireRole} 的 Controller 类或方法，从 {@link UserContext} 中获取当前登录用户角色，
 * 校验是否在允许的角色集合内；若未登录或角色不匹配则抛出对应的 {@link BizException}。
 * 执行顺序设为 {@code @Order(2)}，位于审计日志切面（{@code @Order(1)}）之后，
 * 以便越权拦截异常也能被审计日志完整记录。
 */
@Aspect
@Component
@Order(2)
public class RequireRoleAspect {

    /**
     * 在目标方法执行前校验当前登录用户是否具备注解声明的角色权限。
     *
     * @param joinPoint AOP 连接点
     */
    @Before("@within(com.petcare.common.annotation.RequireRole) || @annotation(com.petcare.common.annotation.RequireRole)")
    public void checkRole(JoinPoint joinPoint) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();

        RequireRole requireRole = method.getAnnotation(RequireRole.class);
        if (requireRole == null) {
            requireRole = joinPoint.getTarget().getClass().getAnnotation(RequireRole.class);
        }
        if (requireRole == null || requireRole.value().length == 0) {
            return;
        }

        String roleCode = UserContext.getRoleCode();
        if (roleCode == null || roleCode.isBlank()) {
            throw new BizException(BizCode.UNAUTHORIZED, "未登录或 Token 已过期");
        }

        boolean allowed = Arrays.asList(requireRole.value()).contains(roleCode);
        if (!allowed) {
            throw new BizException(BizCode.FORBIDDEN, "无权限访问该接口");
        }
    }
}
