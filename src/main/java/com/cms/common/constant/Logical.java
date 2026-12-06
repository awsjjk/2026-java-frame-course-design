package com.cms.common.constant;

/**
 * 多权限组合校验逻辑枚举
 */
public enum Logical {
    /** 必须同时拥有所有声明的权限 */
    AND,
    /** 拥有任意一个声明的权限即可 */
    OR
}
