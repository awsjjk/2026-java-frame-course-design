package com.cms.content.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 文章列表 VO（联表返回分类名与作者名，不含正文大字段）
 */
@Data
public class ArticleVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String title;

    private String summary;

    private String coverUrl;

    private Long categoryId;

    /** 分类名称（联表 cms_category.name） */
    private String categoryName;

    private Long authorId;

    /** 作者昵称（联表 sys_user.nickname） */
    private String authorName;

    private String tags;

    /** 状态：0 草稿、1 待审核、2 已发布、3 已驳回、4 定时待发、5 已下架 */
    private Integer status;

    private Integer isTop;

    private LocalDateTime publishTime;

    private LocalDateTime expireTime;

    private Integer viewCount;

    /** 乐观锁版本号 */
    private Integer version;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
