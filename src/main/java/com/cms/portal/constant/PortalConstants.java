package com.cms.portal.constant;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 模块三（门户与媒资）业务常量。
 * <p>
 * 站点配置采用 cms_site_config 单表多类型设计（site / banner / notice），
 * 其中 site 类型的键必须限定在白名单内，防止接口被利用写入任意配置项。
 */
public final class PortalConstants {

    private PortalConstants() {
    }

    /** 媒资默认分组 */
    public static final String DEFAULT_MEDIA_GROUP = "默认分组";

    /** 站点配置类型：站点信息 */
    public static final String CONFIG_TYPE_SITE = "site";

    /** 站点配置类型：轮播图 */
    public static final String CONFIG_TYPE_BANNER = "banner";

    /** 站点配置类型：站内公告 */
    public static final String CONFIG_TYPE_NOTICE = "notice";

    /** 文章状态：已发布（门户仅展示该状态） */
    public static final int ARTICLE_STATUS_PUBLISHED = 2;

    /** 默认页码 */
    public static final int DEFAULT_PAGE_NUM = 1;

    /** 默认每页条数 */
    public static final int DEFAULT_PAGE_SIZE = 10;

    /** 每页最大条数（与 MyBatis-Plus 分页插件上限保持一致） */
    public static final int MAX_PAGE_SIZE = 50;

    /** 门户首页置顶推荐条数 */
    public static final int HOME_FEATURED_SIZE = 4;

    /** 门户首页最新动态条数 */
    public static final int HOME_LATEST_SIZE = 8;

    /** 门户首页热门排行条数 */
    public static final int HOME_HOT_SIZE = 10;

    /** 门户首页轮播图最大条数 */
    public static final int HOME_BANNER_SIZE = 5;

    /** 门户首页公告最大条数 */
    public static final int HOME_NOTICE_SIZE = 5;

    /** 门户列表排序：最新 */
    public static final String SORT_LATEST = "latest";

    /** 门户列表排序：最热 */
    public static final String SORT_HOT = "hot";

    /** 门户列表排序：置顶优先最新 */
    public static final String SORT_TOP = "top";

    /**
     * 站点配置键白名单（key -> 中文标签），顺序即后台表单展示顺序。
     */
    private static final Map<String, String> SITE_CONFIG_LABELS;

    static {
        Map<String, String> labels = new LinkedHashMap<>();
        labels.put("site_name", "站点名称");
        labels.put("site_logo", "站点 Logo");
        labels.put("site_description", "站点简介");
        labels.put("site_copyright", "底部版权");
        labels.put("site_icp", "ICP 备案号");
        labels.put("site_keywords", "SEO 关键词");
        SITE_CONFIG_LABELS = Collections.unmodifiableMap(labels);
    }

    /**
     * 站点配置键白名单（只读）
     */
    public static Map<String, String> siteConfigLabels() {
        return SITE_CONFIG_LABELS;
    }

    /**
     * 站点配置键白名单列表（保持展示顺序）
     */
    public static List<String> siteConfigKeys() {
        return new ArrayList<>(SITE_CONFIG_LABELS.keySet());
    }

    /**
     * 是否为合法的站点配置键
     */
    public static boolean isSiteConfigKey(String key) {
        return key != null && SITE_CONFIG_LABELS.containsKey(key);
    }

    /**
     * 获取站点配置键对应的中文标签，未登记时回退为键本身
     */
    public static String siteConfigLabel(String key) {
        String label = SITE_CONFIG_LABELS.get(key);
        return label != null ? label : key;
    }

    /**
     * 获取站点配置键的默认排序号（从 1 开始），未登记时返回 99
     */
    public static int siteConfigSortOrder(String key) {
        int index = siteConfigKeys().indexOf(key);
        return index < 0 ? 99 : index + 1;
    }

    /**
     * 是否为合法的轮播/公告类型
     */
    public static boolean isBannerType(String type) {
        return CONFIG_TYPE_BANNER.equals(type) || CONFIG_TYPE_NOTICE.equals(type);
    }

    /**
     * 轮播/公告类型的中文名称
     */
    public static String bannerTypeLabel(String type) {
        if (CONFIG_TYPE_BANNER.equals(type)) {
            return "轮播图";
        }
        if (CONFIG_TYPE_NOTICE.equals(type)) {
            return "站内公告";
        }
        return type;
    }

    /**
     * 归一化门户排序参数，非法值回退为“最新”
     */
    public static String normalizeSort(String sort) {
        if (SORT_HOT.equalsIgnoreCase(sort)) {
            return SORT_HOT;
        }
        if (SORT_TOP.equalsIgnoreCase(sort)) {
            return SORT_TOP;
        }
        return SORT_LATEST;
    }
}
