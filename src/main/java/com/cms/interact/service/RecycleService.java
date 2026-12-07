package com.cms.interact.service;

import com.cms.common.constant.ResultCode;
import com.cms.common.exception.BusinessException;
import com.cms.common.result.PageResult;
import com.cms.common.util.SessionUtil;
import com.cms.interact.mapper.InteractMapper;
import com.cms.interact.vo.ArticleRecycleVO;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecycleService {
  private final InteractMapper mapper;

  public RecycleService(InteractMapper mapper) {
    this.mapper = mapper;
  }

  public PageResult<ArticleRecycleVO> list(String keyword, int page, int size) {
    InteractValidation.page(page, size);
    return PageResult.of(
        mapper.recycleList(keyword, (page - 1) * size, size),
        mapper.recycleCount(keyword),
        page,
        size);
  }

  @Transactional(rollbackFor = Exception.class)
  public int restore(List<Long> requested) {
    List<Long> ids = lockAll(requested);
    for (Long id : ids) {
      if (mapper.restore(id, SessionUtil.getCurrentUsernameOrSystem()) != 1) {
        throw new BusinessException(ResultCode.CONFLICT);
      }
    }
    return ids.size();
  }

  @Transactional(rollbackFor = Exception.class)
  public int permanent(List<Long> requested) {
    List<Long> ids = lockAll(requested);
    for (Long id : ids) {
      mapper.deleteArticleComments(id);
      mapper.deleteHistory(id);
      mapper.deleteAudits(id);
      if (mapper.deleteArticle(id) != 1) {
        throw new BusinessException(ResultCode.CONFLICT);
      }
    }
    return ids.size();
  }

  private List<Long> lockAll(List<Long> requested) {
    List<Long> ids = InteractValidation.ids(requested);
    for (Long id : ids) {
      if (mapper.lockDeletedArticle(id) == null) {
        throw new BusinessException(ResultCode.CONFLICT, "文章已恢复或已删除，请刷新后重试");
      }
    }
    return ids;
  }
}
