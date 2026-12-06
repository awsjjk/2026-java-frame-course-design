package com.cms.common.util;

import java.util.Map;

/**
 * 多维排序字段白名单校验工具（防止动态 ORDER BY SQL 注入）
 */
public final class OrderByUtil {

    private OrderByUtil() {
    }

    /**
     * 根据白名单映射安全拼接 ORDER BY 子句
     *
     * @param sortField      前端传入的排序字段别名（如 publishTime, viewCount, createTime）
     * @param sortDir        排序方向（asc / desc）
     * @param allowedColumns 允许的字段映射（别名 -> 安全 SQL 列名）
     * @param defaultOrderBy 校验未命中时的默认排序表达式
     * @return 安全的 SQL ORDER BY 片段（不含 "ORDER BY" 关键字）
     */
    public static String buildSafeOrderBy(String sortField,
                                          String sortDir,
                                          Map<String, String> allowedColumns,
                                          String defaultOrderBy) {
        if (sortField == null || sortField.trim().isEmpty() || allowedColumns == null) {
            return defaultOrderBy;
        }
        String column = allowedColumns.get(sortField.trim());
        if (column == null) {
            return defaultOrderBy;
        }
        String direction = "asc".equalsIgnoreCase(sortDir) ? "ASC" : "DESC";
        return column + " " + direction;
    }
}
