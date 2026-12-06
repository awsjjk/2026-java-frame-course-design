package com.cms.common.constant;

/**
 * 系统全局常量定义
 */
public final class CommonConstants {

    private CommonConstants() {
    }

    /** HttpSession 中存储当前登录用户对象的 Key */
    public static final String SESSION_LOGIN_USER = "CMS_LOGIN_USER";

    /** HttpSession 中存储当前用户权限集合的 Key（方便 JSP 直接 EL 判断） */
    public static final String SESSION_PERMS = "CMS_USER_PERMS";

    /** HttpSession 中存储当前用户可见菜单树的 Key（方便侧边栏 JSP 渲染） */
    public static final String SESSION_MENUS = "CMS_USER_MENUS";

    /** 超级管理员角色标识 */
    public static final String ROLE_ADMIN = "admin";

    /** 主编/审核员角色标识 */
    public static final String ROLE_CHIEF_EDITOR = "chief_editor";

    /** 内容编辑角色标识 */
    public static final String ROLE_EDITOR = "editor";

    /** 通用启用状态 */
    public static final int STATUS_ENABLED = 1;

    /** 通用禁用状态 */
    public static final int STATUS_DISABLED = 0;

    /** 逻辑删除：未删除 */
    public static final int NOT_DELETED = 0;

    /** 逻辑删除：已删除 */
    public static final int DELETED = 1;

    /** 敏感词策略：替换为指定字符 */
    public static final int SENSITIVE_STRATEGY_REPLACE = 1;

    /** 敏感词策略：直接拦截拒绝 */
    public static final int SENSITIVE_STRATEGY_BLOCK = 2;
}
