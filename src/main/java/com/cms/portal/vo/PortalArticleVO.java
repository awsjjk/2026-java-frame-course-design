package com.cms.portal.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 门户文章列表卡片视图对象。
 * <p>
 * 由自定义 LEFT JOIN SQL 一次性带出分类名称与作者昵称（cms_category / sys_user），
 * 列表查询结果为“1 条列表 SQL + 1 条 COUNT SQL”，彻底消除逐行查分类/作者的 N+1 问题。
 * 同时列表查询不检索 content 大字段（LONGTEXT），降低磁盘 I/O 与网络传输开销。
 */
@Data
public class PortalArticleVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String title;

    private String summary;

    /** 封面图 URL，可能为空（前端渲染纯文字卡片） */
    private String coverUrl;

    private Long categoryId;

    /** 联表带出的分类名称 */
    private String categoryName;

    /** 联表带出的作者昵称 */
    private String authorName;

    /** 是否置顶：0 否，1 是 */
    private Integer isTop;

    private Integer viewCount;

    private LocalDateTime publishTime;

    /** 格式化后的发布时间（由 SQL DATE_FORMAT 生成，供 JSP 直接输出） */
    private String publishTimeText;

    /** 标签（逗号分隔） */
    private String tags;
}
