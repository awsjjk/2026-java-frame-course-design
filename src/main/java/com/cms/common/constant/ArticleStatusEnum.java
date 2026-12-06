package com.cms.common.constant;

import lombok.Getter;

/**
 * 文章状态枚举（对应 cms_article.status）
 * 0 草稿、1 待审核、2 已发布、3 已驳回、4 定时待发、5 已下架
 */
@Getter
public enum ArticleStatusEnum {

    DRAFT(0, "草稿"),
    PENDING_AUDIT(1, "待审核"),
    PUBLISHED(2, "已发布"),
    REJECTED(3, "已驳回"),
    SCHEDULED(4, "定时待发"),
    OFFLINE(5, "已下架");

    private final int code;
    private final String label;

    ArticleStatusEnum(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public static ArticleStatusEnum fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (ArticleStatusEnum value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        return null;
    }
}
