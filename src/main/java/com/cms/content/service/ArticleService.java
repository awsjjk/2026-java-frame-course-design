package com.cms.content.service;

import com.cms.common.result.PageResult;
import com.cms.content.dto.ArticleSaveDTO;
import com.cms.content.vo.ArticleDetailVO;
import com.cms.content.vo.ArticleHistoryVO;
import com.cms.content.vo.ArticleVO;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 文章采编业务接口
 */
public interface ArticleService {

    /**
     * 多条件分页查询文章
     *
     * @param keyword    标题 / 摘要 / 作者昵称模糊关键字
     * @param categoryId 分类 ID，自动包含其全部子分类
     * @param status     文章状态，为空表示全部
     * @param isTop      是否置顶筛选
     * @param startTime  创建时间起（含）
     * @param endTime    创建时间止（含）
     * @param sortField  排序字段别名（publishTime / viewCount / createTime / updateTime）
     * @param sortDir    asc 或 desc
     */
    PageResult<ArticleVO> pageArticles(long pageNum,
                                       long pageSize,
                                       String keyword,
                                       Long categoryId,
                                       Integer status,
                                       Integer isTop,
                                       LocalDateTime startTime,
                                       LocalDateTime endTime,
                                       String sortField,
                                       String sortDir);

    /**
     * 查询文章详情（含正文）
     */
    ArticleDetailVO getArticle(Long id);

    /**
     * 新增文章，初始状态为草稿
     */
    Long createArticle(ArticleSaveDTO dto);

    /**
     * 编辑文章（乐观锁校验；已发布文章编辑后自动转待审核并留存历史快照）
     */
    void updateArticle(Long id, ArticleSaveDTO dto);

    /**
     * 提交审核（草稿 / 已驳回 → 待审核）
     */
    void submitAudit(Long id);

    /**
     * 撤回审核（待审核 → 草稿，允许作者修改后重新提交）
     */
    void withdrawAudit(Long id);

    /**
     * 删除文章（逻辑删除进回收站）
     */
    void deleteArticle(Long id);

    /**
     * 批量发布：需审核权限，直接把选中文章置为已发布
     */
    void batchPublish(List<Long> ids);

    /**
     * 批量下架
     */
    void batchOffline(List<Long> ids);

    /**
     * 批量删除（逻辑删除）
     */
    void batchDelete(List<Long> ids);

    /**
     * 查询文章历史版本列表（不含正文）
     */
    List<ArticleHistoryVO> listHistory(Long articleId);

    /**
     * 查询单个历史版本详情（含正文）
     */
    ArticleHistoryVO getHistoryDetail(Long articleId, Long historyId);

    /**
     * 回滚到指定历史版本
     */
    void rollback(Long articleId, Long historyId);
}
