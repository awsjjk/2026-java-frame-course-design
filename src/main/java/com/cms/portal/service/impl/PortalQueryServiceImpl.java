package com.cms.portal.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cms.common.constant.ResultCode;
import com.cms.common.exception.BusinessException;
import com.cms.common.result.PageResult;
import com.cms.portal.constant.PortalConstants;
import com.cms.portal.mapper.CmsPortalQueryMapper;
import com.cms.portal.service.CmsSiteConfigService;
import com.cms.portal.service.PortalQueryService;
import com.cms.portal.vo.PortalArticleDetailVO;
import com.cms.portal.vo.PortalArticleVO;
import com.cms.portal.vo.PortalCategoryVO;
import com.cms.portal.vo.PortalHomeVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 企业门户只读查询业务实现。
 * <p>
 * 性能设计（对应 SRS 第 5 章 N+1 专项优化）：
 * <ul>
 *     <li>分类导航：1 条 SQL 拉取全部启用分类 → 内存 Map 以 O(N) 组装无限级树，无递归查库；</li>
 *     <li>文章列表：1 条 LEFT JOIN 列表 SQL + 1 条 COUNT SQL 带出分类名与作者昵称，不检索 content 大字段；</li>
 *     <li>文章详情：1 条详情 SQL + 1 条浏览量原子自增 + 2 条上下篇查询（固定条数，与数据量无关）。</li>
 * </ul>
 */
@Service
public class PortalQueryServiceImpl implements PortalQueryService {

    /** 关键词最大长度，防止超长 LIKE 拖慢查询 */
    private static final int MAX_KEYWORD_LENGTH = 100;

    @Autowired
    private CmsPortalQueryMapper cmsPortalQueryMapper;

    @Autowired
    private CmsSiteConfigService cmsSiteConfigService;

    @Override
    public PortalHomeVO loadHome() {
        PortalHomeVO home = new PortalHomeVO();
        home.setSiteConfig(cmsSiteConfigService.getSiteConfigMap());
        home.setNavCategories(buildCategoryTree(cmsPortalQueryMapper.selectEnabledCategories()));
        home.setBanners(cmsSiteConfigService.listActiveBanners(PortalConstants.HOME_BANNER_SIZE));
        home.setNotices(cmsSiteConfigService.listActiveNotices(PortalConstants.HOME_NOTICE_SIZE));
        home.setFeaturedArticles(cmsPortalQueryMapper.selectPublishedArticles(
                PortalConstants.HOME_FEATURED_SIZE, 1, PortalConstants.SORT_LATEST));
        home.setLatestArticles(cmsPortalQueryMapper.selectPublishedArticles(
                PortalConstants.HOME_LATEST_SIZE, null, PortalConstants.SORT_LATEST));
        home.setHotArticles(cmsPortalQueryMapper.selectPublishedArticles(
                PortalConstants.HOME_HOT_SIZE, null, PortalConstants.SORT_HOT));
        home.setPublishedCount(cmsPortalQueryMapper.countPublishedArticles());
        return home;
    }

    @Override
    public List<PortalCategoryVO> listCategoryTree() {
        return buildCategoryTree(cmsPortalQueryMapper.selectEnabledCategories());
    }

    @Override
    public PortalCategoryVO getCategory(Long categoryId) {
        if (categoryId == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "分类不存在或已禁用");
        }
        PortalCategoryVO target = findInTree(listCategoryTree(), categoryId);
        if (target == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "分类不存在或已禁用");
        }
        return target;
    }

    @Override
    public List<PortalCategoryVO> getBreadcrumb(Long categoryId) {
        if (categoryId == null) {
            return new ArrayList<>();
        }
        Map<Long, PortalCategoryVO> index = indexCategories(cmsPortalQueryMapper.selectEnabledCategories());
        PortalCategoryVO cursor = index.get(categoryId);
        if (cursor == null) {
            return new ArrayList<>();
        }
        LinkedList<PortalCategoryVO> breadcrumb = new LinkedList<>();
        Set<Long> visited = new HashSet<>();
        while (cursor != null && visited.add(cursor.getId())) {
            breadcrumb.addFirst(cursor);
            cursor = cursor.getParentId() == null ? null : index.get(cursor.getParentId());
        }
        return new ArrayList<>(breadcrumb);
    }

    @Override
    public PageResult<PortalArticleVO> pageArticles(Long categoryId, String keyword, String sort,
                                                    long pageNum, long pageSize) {
        long current = pageNum < 1 ? PortalConstants.DEFAULT_PAGE_NUM : pageNum;
        long size = pageSize < 1 ? PortalConstants.DEFAULT_PAGE_SIZE
                : Math.min(pageSize, PortalConstants.MAX_PAGE_SIZE);

        List<Long> categoryIds = null;
        if (categoryId != null) {
            // 一次拉取全量启用分类后在内存求子树 ID 集合，分类筛选包含所有子分类且无递归查库
            categoryIds = collectSubtreeIds(cmsPortalQueryMapper.selectEnabledCategories(), categoryId);
            if (categoryIds.isEmpty()) {
                throw new BusinessException(ResultCode.NOT_FOUND, "分类不存在或已禁用");
            }
        }

        IPage<PortalArticleVO> page = cmsPortalQueryMapper.selectPublishedArticlePage(
                new Page<>(current, size),
                categoryIds,
                normalizeKeyword(keyword),
                PortalConstants.normalizeSort(sort));
        return PageResult.of(page);
    }

    @Override
    public PortalArticleDetailVO getArticleDetail(Long articleId, boolean incrementView) {
        PortalArticleDetailVO detail = cmsPortalQueryMapper.selectPublishedArticleDetail(articleId);
        if (detail == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在、未发布或已下架");
        }

        if (incrementView) {
            int updated = cmsPortalQueryMapper.incrementViewCount(articleId);
            if (updated > 0) {
                int current = detail.getViewCount() == null ? 0 : detail.getViewCount();
                detail.setViewCount(current + 1);
            }
        }

        if (detail.getPublishTime() != null) {
            detail.setPrevArticle(cmsPortalQueryMapper.selectAdjacentArticle(
                    detail.getPublishTime(), articleId, "prev"));
            detail.setNextArticle(cmsPortalQueryMapper.selectAdjacentArticle(
                    detail.getPublishTime(), articleId, "next"));
        }
        return detail;
    }

    @Override
    public List<PortalCategoryVO> buildCategoryTree(List<PortalCategoryVO> flatCategories) {
        List<PortalCategoryVO> roots = new ArrayList<>();
        if (flatCategories == null || flatCategories.isEmpty()) {
            return roots;
        }

        Map<Long, PortalCategoryVO> nodeMap = new LinkedHashMap<>(flatCategories.size());
        for (PortalCategoryVO category : flatCategories) {
            if (category.getId() == null) {
                continue;
            }
            category.setChildren(new ArrayList<>());
            nodeMap.put(category.getId(), category);
        }

        for (PortalCategoryVO node : nodeMap.values()) {
            Long parentId = node.getParentId();
            if (parentId == null || parentId == 0L || !nodeMap.containsKey(parentId)) {
                // 父分类已禁用或数据异常时，节点提升为顶级，避免门户导航丢失该分类
                roots.add(node);
            } else {
                nodeMap.get(parentId).getChildren().add(node);
            }
        }
        return roots;
    }

    // ===================== 内部方法 =====================

    /**
     * 以父分类为键建立索引（含虚拟根 0）
     */
    private Map<Long, PortalCategoryVO> indexCategories(List<PortalCategoryVO> flatCategories) {
        Map<Long, PortalCategoryVO> index = new HashMap<>(flatCategories.size());
        for (PortalCategoryVO category : flatCategories) {
            if (category.getId() != null) {
                index.put(category.getId(), category);
            }
        }
        return index;
    }

    /**
     * 在分类树中深度优先查找节点
     */
    private PortalCategoryVO findInTree(List<PortalCategoryVO> tree, Long categoryId) {
        Deque<PortalCategoryVO> stack = new ArrayDeque<>(tree);
        while (!stack.isEmpty()) {
            PortalCategoryVO node = stack.pop();
            if (categoryId.equals(node.getId())) {
                return node;
            }
            if (node.getChildren() != null) {
                for (PortalCategoryVO child : node.getChildren()) {
                    stack.push(child);
                }
            }
        }
        return null;
    }

    /**
     * 计算“自身 + 全部子孙”分类 ID 集合，用于包含子分类的文章筛选
     */
    private List<Long> collectSubtreeIds(List<PortalCategoryVO> flatCategories, Long rootId) {
        Map<Long, PortalCategoryVO> index = indexCategories(flatCategories);
        if (!index.containsKey(rootId)) {
            return Collections.emptyList();
        }

        Map<Long, List<Long>> childrenOf = new HashMap<>();
        for (PortalCategoryVO category : flatCategories) {
            if (category.getId() == null) {
                continue;
            }
            Long parentId = category.getParentId() == null ? 0L : category.getParentId();
            childrenOf.computeIfAbsent(parentId, key -> new ArrayList<>()).add(category.getId());
        }

        List<Long> ids = new ArrayList<>();
        Deque<Long> queue = new ArrayDeque<>();
        Set<Long> visited = new HashSet<>();
        queue.add(rootId);
        while (!queue.isEmpty()) {
            Long id = queue.poll();
            if (!visited.add(id)) {
                continue;
            }
            ids.add(id);
            List<Long> children = childrenOf.get(id);
            if (children != null) {
                queue.addAll(children);
            }
        }
        return ids;
    }

    private String normalizeKeyword(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return null;
        }
        String trimmed = keyword.trim();
        return trimmed.length() > MAX_KEYWORD_LENGTH ? trimmed.substring(0, MAX_KEYWORD_LENGTH) : trimmed;
    }
}
