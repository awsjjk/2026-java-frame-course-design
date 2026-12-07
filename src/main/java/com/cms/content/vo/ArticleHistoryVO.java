package com.cms.content.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 文章历史版本 VO（列表不返回正文，预览时按需查询）
 */
@Data
public class ArticleHistoryVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long articleId;

    private Integer versionNum;

    private String title;

    private String summary;

    private String coverUrl;

    private String remark;

    private String createBy;

    private LocalDateTime createTime;

    /** 正文 HTML（仅预览单条时填充） */
    private String content;
}
