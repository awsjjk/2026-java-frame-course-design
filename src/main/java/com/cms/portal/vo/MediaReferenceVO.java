package com.cms.portal.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 媒资引用检测结果对象。
 * <p>
 * 删除素材前同时检查 cms_article（封面图 + 正文内联图片）与 cms_site_config
 * （站点 Logo、轮播图），存在引用时拒绝删除，防止门户页面出现破图。
 */
@Data
public class MediaReferenceVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long mediaId;

    private String fileName;

    private String fileUrl;

    /** 引用了该素材的文章数量 */
    private int articleCount;

    /** 引用了该素材的站点配置数量（Logo / 轮播图） */
    private int siteConfigCount;

    /** 引用的文章标题（最多 5 条，用于前端提示） */
    private List<String> articleTitles = new ArrayList<>();

    /** 引用总数 */
    public int getTotalCount() {
        return articleCount + siteConfigCount;
    }

    /** 是否仍被引用（被引用则禁止删除） */
    public boolean isReferenced() {
        return getTotalCount() > 0;
    }
}
