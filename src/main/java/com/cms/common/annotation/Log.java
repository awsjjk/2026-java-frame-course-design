package com.cms.common.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Spring AOP 操作审计日志注解
 * 标注在需要留痕的 Controller 方法上，由 {@link com.cms.common.aspect.OperLogAspect} 环绕记录
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Log {

    /**
     * 所属业务模块，例如 "用户管理"、"文章管理"、"审核中心"
     */
    String module();

    /**
     * 操作动作描述，例如 "新增用户"、"批量发布"、"审核驳回"
     */
    String action();
}
