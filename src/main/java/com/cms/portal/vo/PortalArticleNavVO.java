package com.cms.portal.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 门户文章上下篇导航视图对象（仅需 ID 与标题）
 */
@Data
public class PortalArticleNavVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String title;
}
