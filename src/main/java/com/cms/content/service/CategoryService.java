package com.cms.content.service;

import com.cms.content.dto.CategorySaveDTO;
import com.cms.content.vo.CategoryVO;

import java.util.List;

/**
 * 内容分类业务接口
 */
public interface CategoryService {

    /**
     * 查询分类树（无限级，内存组装）
     *
     * @param onlyEnabled 为 true 时只返回启用状态的分类（文章编辑下拉、门户导航使用）
     */
    List<CategoryVO> listTree(boolean onlyEnabled);

    /**
     * 新增分类
     */
    Long createCategory(CategorySaveDTO dto);

    /**
     * 编辑分类
     */
    void updateCategory(Long id, CategorySaveDTO dto);

    /**
     * 分类状态启停（禁用后门户不展示、新建文章不可选）
     */
    void updateStatus(Long id, Integer status);

    /**
     * 删除分类（存在子分类或关联文章时拒绝）
     */
    void deleteCategory(Long id);
}
