package com.cms.portal.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 门户文章详情视图对象。
 * <p>
 * 在列表字段基础上补充正文 HTML、标签以及上一篇/下一篇导航。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PortalArticleDetailVO extends PortalArticleVO {

    private static final long serialVersionUID = 1L;

    /** 正文 HTML（模块二入库前已用 Jsoup 清洗，门户以服务端渲染方式输出） */
    private String content;

    /** 上一篇（发布时间更早） */
    private PortalArticleNavVO prevArticle;

    /** 下一篇（发布时间更晚） */
    private PortalArticleNavVO nextArticle;
}
