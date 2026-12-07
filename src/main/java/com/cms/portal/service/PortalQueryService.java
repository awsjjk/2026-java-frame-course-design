package com.cms.portal.service;

import com.cms.common.result.PageResult;
import com.cms.portal.vo.PortalArticleDetailVO;
import com.cms.portal.vo.PortalArticleVO;
import com.cms.portal.vo.PortalCategoryVO;
import com.cms.portal.vo.PortalHomeVO;

import java.util.List;

/**
 * 企业门户只读查询业务接口。
 * <p>
 * 负责门户首页聚合、分类树导航、分类/检索列表与文章详情（含浏览量原子自增、上下篇导航）。
 */
public interface PortalQueryService {

    /**
     * 聚合门户首页所需的全部数据
     *
     * @return 门户首页视图对象
     */
    PortalHomeVO loadHome();

    /**
     * 查询启用中的分类树（单条 SQL 拉取全量后在内存 O(N) 建树）
     *
     * @return 分类树
     */
    List<PortalCategoryVO> listCategoryTree();

    /**
     * 查询指定分类（不存在或已禁用时抛出 404 业务异常）
     *
     * @param categoryId 分类 ID
     * @return 分类节点
     */
    PortalCategoryVO getCategory(Long categoryId);

    /**
     * 查询分类的面包屑路径（从顶级分类到当前分类）
     *
     * @param categoryId 分类 ID
     * @return 面包屑节点列表
     */
    List<PortalCategoryVO> getBreadcrumb(Long categoryId);

    /**
     * 门户文章分页检索（自动包含所选分类的子分类）
     *
     * @param categoryId 分类 ID，为空表示全部分类
     * @param keyword    标题/摘要/标签关键词，为空表示不检索
     * @param sort       排序：latest / hot / top
     * @param pageNum    页码
     * @param pageSize   每页条数
     * @return 分页结果
     */
    PageResult<PortalArticleVO> pageArticles(Long categoryId, String keyword, String sort, long pageNum, long pageSize);

    /**
     * 查询文章详情。
     *
     * @param articleId    文章 ID
     * @param incrementView 是否原子递增浏览量（详情页访问为 true）
     * @return 文章详情（含正文与上下篇导航）
     */
    PortalArticleDetailVO getArticleDetail(Long articleId, boolean incrementView);

    /**
     * 内存组装分类树（供门户导航与单元测试使用）
     *
     * @param flatCategories 扁平分类列表
     * @return 分类树
     */
    List<PortalCategoryVO> buildCategoryTree(List<PortalCategoryVO> flatCategories);
}
