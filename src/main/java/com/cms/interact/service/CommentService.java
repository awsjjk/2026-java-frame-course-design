package com.cms.interact.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cms.common.constant.ResultCode;
import com.cms.common.exception.BusinessException;
import com.cms.common.result.PageResult;
import com.cms.interact.dto.CommentSaveDTO;
import com.cms.interact.entity.CmsComment;
import com.cms.interact.mapper.CommentMapper;
import com.cms.interact.mapper.InteractMapper;
import java.util.*;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CommentService {
  private final InteractMapper queries;
  private final CommentMapper comments;
  private final SensitiveWordService sensitive;

  public CommentService(
      InteractMapper queries, CommentMapper comments, SensitiveWordService sensitive) {
    this.queries = queries;
    this.comments = comments;
    this.sensitive = sensitive;
  }

  @Transactional(readOnly = true)
  public PageResult<CmsComment> publicList(Long articleId, int page, int size) {
    InteractValidation.page(page, size);
    if (queries.visibleArticle(articleId) == null) {
      throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在或尚未发布");
    }
    long total = queries.countRoots(articleId);
    List<CmsComment> roots = queries.roots(articleId, (page - 1) * size, size);
    if (!roots.isEmpty()) {
      Map<Long, CmsComment> byId = new HashMap<>();
      roots.forEach(root -> byId.put(root.getId(), root));
      for (CmsComment reply : queries.replies(roots.stream().map(CmsComment::getId).toList())) {
        CmsComment root = byId.get(reply.getParentId());
        if (root != null && Objects.equals(root.getArticleId(), reply.getArticleId())) {
          root.getReplies().add(reply);
        }
      }
    }
    return PageResult.of(roots, total, page, size);
  }

  @Transactional(rollbackFor = Exception.class)
  public Long create(CommentSaveDTO dto) {
    if (dto == null || dto.getArticleId() == null || dto.getArticleId() <= 0) {
      throw new BusinessException("请选择有效文章");
    }
    // 与回收站物理删除保持同一文章行锁顺序，防止检查后被删除。
    if (queries.lockVisibleArticle(dto.getArticleId()) == null) {
      throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在或尚未发布");
    }
    String nickname = plain(dto.getNickname(), 50, "昵称");
    String content = plain(dto.getContent(), 1000, "评论");
    nickname = sensitive.filter(nickname);
    content = sensitive.filter(content);
    InteractValidation.text(nickname, 50, "过滤后的昵称");
    InteractValidation.text(content, 1000, "过滤后的评论");
    long parentId = dto.getParentId() == null ? 0 : dto.getParentId();
    if (parentId < 0) {
      throw new BusinessException("回复对象无效");
    }
    CmsComment result = new CmsComment();
    if (parentId > 0) {
      CmsComment target = comments.selectById(parentId);
      if (target == null
          || !Objects.equals(target.getArticleId(), dto.getArticleId())
          || !Integer.valueOf(1).equals(target.getStatus())) {
        throw new BusinessException("回复对象不存在、已隐藏或不属于该文章");
      }
      long rootId = target.getParentId() == 0 ? target.getId() : target.getParentId();
      CmsComment root = queries.lockComment(rootId);
      if (root == null
          || root.getStatus() != 1
          || !Objects.equals(root.getArticleId(), dto.getArticleId())) {
        throw new BusinessException("主评论已隐藏或删除");
      }
      // 固定先主评论、后回复的锁顺序；加锁后复查回复目标，防止并发删除。
      if (rootId != parentId) {
        CmsComment lockedTarget = queries.lockComment(parentId);
        if (lockedTarget == null
            || lockedTarget.getStatus() != 1
            || !Objects.equals(lockedTarget.getParentId(), rootId)
            || !Objects.equals(lockedTarget.getArticleId(), dto.getArticleId())) {
          throw new BusinessException("回复对象已隐藏或删除");
        }
        target = lockedTarget;
      }
      result.setParentId(rootId);
      result.setReplyToNickname(target.getNickname());
    } else {
      result.setParentId(0L);
    }
    result.setArticleId(dto.getArticleId());
    result.setNickname(nickname);
    result.setContent(content);
    result.setStatus(1);
    comments.insert(result);
    return result.getId();
  }

  private String plain(String text, int max, String field) {
    InteractValidation.text(text, max, field);
    return InteractValidation.text(Jsoup.parseBodyFragment(text).text(), max, field);
  }

  public PageResult<CmsComment> adminList(
      String keyword, Long articleId, Integer status, int page, int size) {
    InteractValidation.page(page, size);
    if (status != null && status != 0 && status != 1) {
      throw new BusinessException("评论状态无效");
    }
    QueryWrapper<CmsComment> query = new QueryWrapper<>();
    query.eq(articleId != null, "article_id", articleId).eq(status != null, "status", status);
    if (keyword != null && !keyword.isBlank()) {
      query.and(q -> q.like("content", keyword).or().like("nickname", keyword));
    }
    query.orderByDesc("id");
    return PageResult.of(comments.selectPage(new Page<>(page, size), query));
  }

  @Transactional(rollbackFor = Exception.class)
  public void status(Long id, int status) {
    if (status != 0 && status != 1) {
      throw new BusinessException("评论状态无效");
    }
    if (queries.lockComment(id) == null) {
      throw new BusinessException(ResultCode.NOT_FOUND, "评论不存在");
    }
    queries.changeCommentStatus(id, status);
  }

  @Transactional(rollbackFor = Exception.class)
  public void delete(Long id) {
    if (queries.lockComment(id) == null) {
      throw new BusinessException(ResultCode.NOT_FOUND, "评论不存在");
    }
    queries.deleteComment(id);
  }
}
