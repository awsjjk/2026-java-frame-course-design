package com.cms.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cms.content.entity.CmsArticleHistory;
import com.cms.content.vo.ArticleHistoryVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 文章历史版本快照 Mapper
 */
public interface CmsArticleHistoryMapper extends BaseMapper<CmsArticleHistory> {

    /**
     * 查询指定文章的全部历史版本（按版本号倒序）
     */
    List<ArticleHistoryVO> selectHistoryByArticleId(@Param("articleId") Long articleId);

    /**
     * 查询指定文章当前最大的版本号（无历史时返回 0）
     */
    Integer selectMaxVersionNum(@Param("articleId") Long articleId);
}
