package com.cms.portal.vo;

import com.cms.portal.entity.CmsSiteConfig;
import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 门户首页聚合视图对象。
 * <p>
 * 一次请求聚合“站点信息 + 导航分类树 + 轮播图 + 公告条 + 置顶推荐 + 最新动态 + 热门排行”，
 * 由 PortalViewController 以服务端渲染方式交给 portal/index.jsp，避免门户首屏发起多次 AJAX。
 */
@Data
public class PortalHomeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 站点配置键值对（供 portal-header.jsp / portal-footer.jsp 的 EL 使用） */
    private Map<String, String> siteConfig = new LinkedHashMap<>();

    /** 启用中的顶部导航分类树（只含 status = 1 的分类） */
    private List<PortalCategoryVO> navCategories = new ArrayList<>();

    /** 启用中的轮播图（type = banner，按 sort_order 升序） */
    private List<CmsSiteConfig> banners = new ArrayList<>();

    /** 启用中的站内公告（type = notice） */
    private List<CmsSiteConfig> notices = new ArrayList<>();

    /** 置顶推荐文章 */
    private List<PortalArticleVO> featuredArticles = new ArrayList<>();

    /** 最新发布文章 */
    private List<PortalArticleVO> latestArticles = new ArrayList<>();

    /** 热门排行 Top 10 */
    private List<PortalArticleVO> hotArticles = new ArrayList<>();

    /** 全站已发布文章总数（首页展示用） */
    private long publishedCount;

    public Map<String, String> getSiteConfig() {
        return siteConfig == null ? Collections.emptyMap() : siteConfig;
    }
}
