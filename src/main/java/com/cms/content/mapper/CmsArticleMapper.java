package com.cms.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cms.content.entity.CmsArticle;
import com.cms.content.vo.ArticleDetailVO;
import com.cms.content.vo.ArticleVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 文章 Mapper。
 * <p>
 * 列表分页采用自定义联表 SQL：一次性 LEFT JOIN 分类与作者，把“1 + 2N”次查询压缩为
 * 1 次列表 SQL + 1 次 COUNT SQL，并在列表查询中排除 content 大字段，彻底解决 N+1 瓶颈。
 */
public interface CmsArticleMapper extends BaseMapper<CmsArticle> {

    /**
     * 后台文章分页检索（联表返回分类名与作者名，不查询正文大字段）
     *
     * @param page        分页参数
     * @param keyword     标题/摘要关键词
     * @param categoryIds 分类范围（含所选分类的子孙分类），为空表示不限
     * @param status      文章状态
     * @param authorId    作者范围（内容编辑数据隔离时传入本人 ID）
     * @param isTop       是否置顶
     * @param startTime   创建时间起
     * @param endTime     创建时间止
     * @param orderBy     已通过白名单校验的排序片段
     */
    IPage<ArticleVO> selectArticlePage(Page<ArticleVO> page,
                                       @Param("keyword") String keyword,
                                       @Param("categoryIds") List<Long> categoryIds,
                                       @Param("status") Integer status,
                                       @Param("authorId") Long authorId,
                                       @Param("isTop") Integer isTop,
                                       @Param("startTime") LocalDateTime startTime,
                                       @Param("endTime") LocalDateTime endTime,
                                       @Param("orderBy") String orderBy);

    /**
     * 查询文章详情（含正文大字段，联表带出分类名与作者名）
     */
    ArticleDetailVO selectArticleDetail(@Param("id") Long id);

    /**
     * 审核中心待审列表（联表返回分类名与作者名）
     */
    IPage<ArticleVO> selectAuditPage(Page<ArticleVO> page, @Param("keyword") String keyword);

    /**
     * 状态流转更新（审核、批量发布/下架走独立更新，不与编辑乐观锁混用）
     */
    int updateStatusById(@Param("id") Long id,
                         @Param("status") Integer status,
                         @Param("publishTime") LocalDateTime publishTime);

    /**
     * 带原状态 CAS 校验的状态流转更新，防止并发审核或重复提交/撤回
     */
    int updateStatusByIdIfMatch(@Param("id") Long id,
                                @Param("expectedStatus") Integer expectedStatus,
                                @Param("status") Integer status,
                                @Param("publishTime") LocalDateTime publishTime);

    /**
     * 批量状态更新
     */
    int batchUpdateStatus(@Param("ids") List<Long> ids,
                          @Param("status") Integer status,
                          @Param("publishTime") LocalDateTime publishTime);
}
