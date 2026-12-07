package com.cms.portal.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.cms.portal.vo.PortalArticleDetailVO;
import com.cms.portal.vo.PortalArticleNavVO;
import com.cms.portal.vo.PortalArticleVO;
import com.cms.portal.vo.PortalCategoryVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 企业门户只读查询 Mapper（模块三的“门户查询服务”）。
 * <p>
 * 门户展示只读取模块二维护的 cms_article / cms_category 与模块一维护的 sys_user，
 * 不写入任何内容数据，模块边界清晰：
 * <ul>
 *     <li>列表查询通过 LEFT JOIN 带出分类名与作者昵称，1 条列表 SQL + 1 条 COUNT SQL，无 N+1；</li>
 *     <li>列表不检索 content 大字段（LONGTEXT），仅在详情页按主键读取正文；</li>
 *     <li>全部门户查询都强制过滤“已发布 + 未删除 + 分类启用 + 未过期”。</li>
 * </ul>
 */
public interface CmsPortalQueryMapper {

    /**
     * 一次性查询全部启用中的分类（status = 1），供 Service 层内存组装分类树
     *
     * @return 扁平分类列表
     */
    List<PortalCategoryVO> selectEnabledCategories();

    /**
     * 门户文章分页检索（关键词 + 分类含子分类 + 多维排序）
     *
     * @param page        分页参数（由 MyBatis-Plus 分页插件处理）
     * @param categoryIds 分类 ID 集合；为空表示不限分类
     * @param keyword     标题/摘要/标签模糊关键词；为空表示不检索
     * @param sort        排序标识：latest / hot / top
     * @return 分页结果
     */
    IPage<PortalArticleVO> selectPublishedArticlePage(IPage<PortalArticleVO> page,
                                                     @Param("categoryIds") List<Long> categoryIds,
                                                     @Param("keyword") String keyword,
                                                     @Param("sort") String sort);

    /**
     * 门户首页栏目文章查询（置顶推荐 / 最新动态 / 热门排行共用）
     *
     * @param limit 最大条数
     * @param isTop 是否置顶：1 仅置顶，null 不限
     * @param sort  排序标识：latest / hot / top
     * @return 文章卡片列表
     */
    List<PortalArticleVO> selectPublishedArticles(@Param("limit") int limit,
                                                  @Param("isTop") Integer isTop,
                                                  @Param("sort") String sort);

    /**
     * 按主键查询已发布文章详情（含正文与大字段，仅详情页调用）
     *
     * @param id 文章 ID
     * @return 文章详情；不存在或不可展示时返回 null
     */
    PortalArticleDetailVO selectPublishedArticleDetail(@Param("id") Long id);

    /**
     * 原子递增浏览量（view_count = view_count + 1，避免“先查后写”的并发覆盖）
     *
     * @param id 文章 ID
     * @return 受影响行数
     */
    int incrementViewCount(@Param("id") Long id);

    /**
     * 查询发布时间相邻的上一篇/下一篇（按发布时间的复合条件，保证同一时刻也稳定）
     *
     * @param publishTime 当前文章的发布时间
     * @param id          当前文章 ID
     * @param direction   prev（更早发布） / next（更晚发布）
     * @return 相邻文章；不存在时返回 null
     */
    PortalArticleNavVO selectAdjacentArticle(@Param("publishTime") LocalDateTime publishTime,
                                             @Param("id") Long id,
                                             @Param("direction") String direction);

    /**
     * 统计全站已发布文章总数（门户首页展示）
     *
     * @return 文章总数
     */
    long countPublishedArticles();
}
