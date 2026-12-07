package com.cms.content.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文章详情 VO（在列表字段基础上携带正文 HTML）
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ArticleDetailVO extends ArticleVO {

    private static final long serialVersionUID = 1L;

    /** 正文 HTML（入库前已由 Jsoup 清洗） */
    private String content;

    private Integer isDeleted;
}
