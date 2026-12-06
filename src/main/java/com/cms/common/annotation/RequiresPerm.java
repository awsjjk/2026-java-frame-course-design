package com.cms.common.annotation;

import com.cms.common.constant.Logical;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Spring AOP 细粒度接口权限校验注解
 * 标注在 Controller 方法或类上，由 {@link com.cms.common.aspect.PermissionAspect} 拦截校验
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequiresPerm {

    /**
     * 所需的权限标识列表，例如 {"cms:article:audit"}
     */
    String[] value();

    /**
     * 多个权限标识的组合逻辑，默认 AND（全部满足）
     */
    Logical logical() default Logical.AND;
}
