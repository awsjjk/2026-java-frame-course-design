package com.cms.common.aspect;

import com.cms.common.annotation.RequiresPerm;
import com.cms.common.constant.Logical;
import com.cms.common.exception.ForbiddenException;
import com.cms.common.exception.UnauthorizedException;
import com.cms.common.model.LoginUser;
import com.cms.common.util.SessionUtil;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Set;

/**
 * Spring AOP 细粒度接口权限校验切面（评分核心项）
 * 拦截标注了 {@link RequiresPerm} 的 Controller 方法，校验当前会话用户是否拥有对应权限标识。
 * 超级管理员（roleKey = admin）自动拥有全部权限；校验不通过抛出 403 {@link ForbiddenException}。
 */
@Aspect
@Order(1)
@Component
public class PermissionAspect {

    private static final Logger log = LoggerFactory.getLogger(PermissionAspect.class);

    @Before("@annotation(requiresPerm)")
    public void checkPermission(JoinPoint joinPoint, RequiresPerm requiresPerm) {
        LoginUser loginUser = SessionUtil.getLoginUser();
        if (loginUser == null) {
            throw new UnauthorizedException("请先登录后再执行该操作");
        }

        // 超级管理员放行
        if (loginUser.isAdmin()) {
            return;
        }

        String[] requiredPerms = requiresPerm.value();
        if (requiredPerms == null || requiredPerms.length == 0) {
            return;
        }

        Set<String> userPerms = loginUser.getPerms();
        boolean permitted;
        if (requiresPerm.logical() == Logical.OR) {
            permitted = Arrays.stream(requiredPerms).anyMatch(userPerms::contains);
        } else {
            permitted = Arrays.stream(requiredPerms).allMatch(userPerms::contains);
        }

        if (!permitted) {
            log.warn("AOP 权限拦截: 用户 [{}] 访问 [{}] 缺少权限 {}",
                    loginUser.getUsername(),
                    joinPoint.getSignature().toShortString(),
                    Arrays.toString(requiredPerms));
            throw new ForbiddenException("权限不足，需要权限: " + String.join(", ", requiredPerms));
        }
    }
}
