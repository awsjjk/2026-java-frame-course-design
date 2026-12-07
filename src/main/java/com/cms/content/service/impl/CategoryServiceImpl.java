package com.cms.content.service.impl;

import com.cms.common.constant.CommonConstants;
import com.cms.common.constant.ResultCode;
import com.cms.common.exception.BusinessException;
import com.cms.content.dto.CategorySaveDTO;
import com.cms.content.entity.CmsCategory;
import com.cms.content.mapper.CmsCategoryMapper;
import com.cms.content.service.CategoryService;
import com.cms.content.vo.CategoryVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 内容分类业务实现。
 * <p>
 * 分类树采用「单条 SQL 全量查询 + Map 索引内存组装」，时间复杂度 O(N)，
 * 无论是新增还是门户渲染都不会产生递归查库的 N+1 问题。
 */
@Service
public class CategoryServiceImpl implements CategoryService {

    private static final long ROOT_PARENT_ID = 0L;

    @Autowired
    private CmsCategoryMapper cmsCategoryMapper;

    @Override
    public List<CategoryVO> listTree(boolean onlyEnabled) {
        List<CmsCategory> all = cmsCategoryMapper.selectAllOrdered();
        if (all == null || all.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, CategoryVO> index = new LinkedHashMap<>(all.size());
        for (CmsCategory category : all) {
            if (onlyEnabled && category.getStatus() != null
                    && category.getStatus() != CommonConstants.STATUS_ENABLED) {
                continue;
            }
            index.put(category.getId(), toVO(category));
        }

        List<CategoryVO> roots = new ArrayList<>();
        for (CategoryVO node : index.values()) {
            Long parentId = node.getParentId() == null ? ROOT_PARENT_ID : node.getParentId();
            CategoryVO parent = index.get(parentId);
            if (parent == null || parentId == ROOT_PARENT_ID) {
                roots.add(node);
            } else {
                parent.getChildren().add(node);
            }
        }
        return roots;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createCategory(CategorySaveDTO dto) {
        Long parentId = normalizeParentId(dto.getParentId());
        String name = dto.getName().trim();

        if (parentId != ROOT_PARENT_ID && cmsCategoryMapper.selectById(parentId) == null) {
            throw new BusinessException("父分类不存在，请刷新后重试");
        }
        assertSiblingNameUnique(parentId, name, null);

        CmsCategory category = new CmsCategory();
        category.setParentId(parentId);
        category.setName(name);
        category.setDescription(StringUtils.hasText(dto.getDescription()) ? dto.getDescription().trim() : null);
        category.setSortOrder(dto.getSortOrder() == null ? 0 : dto.getSortOrder());
        category.setStatus(dto.getStatus() == null ? CommonConstants.STATUS_ENABLED : dto.getStatus());
        cmsCategoryMapper.insert(category);
        return category.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateCategory(Long id, CategorySaveDTO dto) {
        CmsCategory existing = cmsCategoryMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "分类不存在");
        }

        Long parentId = normalizeParentId(dto.getParentId());
        if (parentId != ROOT_PARENT_ID) {
            if (parentId.equals(id)) {
                throw new BusinessException("不能将分类自身设为父分类");
            }
            Set<Long> descendants = collectDescendantIds(id);
            if (descendants.contains(parentId)) {
                throw new BusinessException("不能将父分类设置为该分类的子孙节点，否则会形成循环层级");
            }
            if (cmsCategoryMapper.selectById(parentId) == null) {
                throw new BusinessException("父分类不存在，请刷新后重试");
            }
        }

        String name = dto.getName().trim();
        assertSiblingNameUnique(parentId, name, id);

        CmsCategory update = new CmsCategory();
        update.setId(id);
        update.setParentId(parentId);
        update.setName(name);
        update.setDescription(StringUtils.hasText(dto.getDescription()) ? dto.getDescription().trim() : null);
        update.setSortOrder(dto.getSortOrder() == null ? 0 : dto.getSortOrder());
        if (dto.getStatus() != null) {
            update.setStatus(dto.getStatus());
        }
        cmsCategoryMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        CmsCategory existing = cmsCategoryMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "分类不存在");
        }
        CmsCategory update = new CmsCategory();
        update.setId(id);
        update.setStatus(status);
        cmsCategoryMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteCategory(Long id) {
        CmsCategory existing = cmsCategoryMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "分类不存在");
        }

        Long childCount = cmsCategoryMapper.countChildren(id);
        if (childCount != null && childCount > 0) {
            throw new BusinessException("该分类下还有 " + childCount + " 个子分类，请先删除或迁移子分类");
        }

        Long articleCount = cmsCategoryMapper.countArticlesIncludingDeleted(id);
        if (articleCount != null && articleCount > 0) {
            throw new BusinessException("该分类下仍关联 " + articleCount + " 篇文章（含回收站文章），请先迁移文章");
        }

        cmsCategoryMapper.deleteById(id);
    }

    /**
     * 收集指定分类的全部子孙 ID（含自身），用于循环层级校验
     */
    private Set<Long> collectDescendantIds(Long rootId) {
        List<CmsCategory> all = cmsCategoryMapper.selectAllOrdered();
        Map<Long, List<Long>> childrenMap = new HashMap<>();
        for (CmsCategory category : all) {
            if (category.getParentId() == null) {
                continue;
            }
            childrenMap.computeIfAbsent(category.getParentId(), k -> new ArrayList<>()).add(category.getId());
        }

        Set<Long> result = new HashSet<>();
        List<Long> stack = new ArrayList<>();
        stack.add(rootId);
        while (!stack.isEmpty()) {
            Long current = stack.remove(stack.size() - 1);
            if (!result.add(current)) {
                continue;
            }
            List<Long> children = childrenMap.get(current);
            if (children != null) {
                stack.addAll(children);
            }
        }
        return result;
    }

    private void assertSiblingNameUnique(Long parentId, String name, Long excludeId) {
        Long count = cmsCategoryMapper.countSiblingName(parentId, name, excludeId);
        if (count != null && count > 0) {
            throw new BusinessException("同一父分类下已存在名为 [" + name + "] 的分类");
        }
    }

    private Long normalizeParentId(Long parentId) {
        return parentId == null || parentId <= 0 ? ROOT_PARENT_ID : parentId;
    }

    private CategoryVO toVO(CmsCategory category) {
        CategoryVO vo = new CategoryVO();
        vo.setId(category.getId());
        vo.setParentId(category.getParentId());
        vo.setName(category.getName());
        vo.setDescription(category.getDescription());
        vo.setSortOrder(category.getSortOrder());
        vo.setStatus(category.getStatus());
        return vo;
    }
}
