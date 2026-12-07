package com.cms.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cms.content.entity.CmsCategory;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 内容分类 Mapper。
 * <p>
 * 分类树采用“单条 SQL 一次性拉取全部分类 + 内存 O(N) 组装”方案，杜绝递归查库造成的 N+1 问题。
 */
public interface CmsCategoryMapper extends BaseMapper<CmsCategory> {

    /**
     * 一次性查询全部未删除分类，按父节点与排序号升序返回
     */
    List<CmsCategory> selectAllOrdered();

    /**
     * 统计同一父节点下的同名分类数量（用于同级名称唯一校验）
     *
     * @param parentId  父分类 ID
     * @param name      分类名称
     * @param excludeId 编辑时排除自身的分类 ID，新增传 null
     */
    Long countSiblingName(@Param("parentId") Long parentId,
                          @Param("name") String name,
                          @Param("excludeId") Long excludeId);

    /**
     * 统计直接子分类数量
     */
    Long countChildren(@Param("parentId") Long parentId);

    /**
     * 统计关联文章数量（含回收站内的逻辑删除文章，删除分类前必须拦截）
     */
    Long countArticlesIncludingDeleted(@Param("categoryId") Long categoryId);
}
