package com.cms.interact.mapper;

import com.cms.interact.entity.CmsComment;
import com.cms.interact.vo.*;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Param;

public interface InteractMapper {
  Long lockVisibleArticle(@Param("id") Long id);

  Long visibleArticle(@Param("id") Long id);

  CmsComment lockComment(@Param("id") Long id);

  long countRoots(@Param("articleId") Long articleId);

  List<CmsComment> roots(
      @Param("articleId") Long articleId, @Param("offset") int offset, @Param("size") int size);

  List<CmsComment> replies(@Param("ids") List<Long> ids);

  int changeCommentStatus(@Param("id") Long id, @Param("status") int status);

  int deleteComment(@Param("id") Long id);

  long recycleCount(@Param("keyword") String keyword);

  List<ArticleRecycleVO> recycleList(
      @Param("keyword") String keyword, @Param("offset") int offset, @Param("size") int size);

  Long lockDeletedArticle(@Param("id") Long id);

  int restore(@Param("id") Long id, @Param("operator") String operator);

  int deleteHistory(@Param("id") Long id);

  int deleteAudits(@Param("id") Long id);

  int deleteArticleComments(@Param("id") Long id);

  int deleteArticle(@Param("id") Long id);

  int publishDue(@Param("now") LocalDateTime now);

  int offlineDue(@Param("now") LocalDateTime now);

  DashboardStatsVO counters(
      @Param("today") LocalDateTime today,
      @Param("tomorrow") LocalDateTime tomorrow,
      @Param("authorId") Long authorId);

  List<CountPointVO> trend(
      @Param("start") LocalDateTime start,
      @Param("end") LocalDateTime end,
      @Param("authorId") Long authorId);

  List<CountPointVO> categories(@Param("authorId") Long authorId);

  List<HotArticleVO> hotArticles(@Param("authorId") Long authorId);
}
