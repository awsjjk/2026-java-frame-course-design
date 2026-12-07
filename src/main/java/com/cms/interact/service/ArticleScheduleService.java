package com.cms.interact.service;

import com.cms.interact.mapper.InteractMapper;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ArticleScheduleService {
  private final InteractMapper mapper;

  public ArticleScheduleService(InteractMapper mapper) {
    this.mapper = mapper;
  }

  @Transactional(rollbackFor = Exception.class)
  public int publish(LocalDateTime now) {
    return mapper.publishDue(now);
  }

  @Transactional(rollbackFor = Exception.class)
  public int offline(LocalDateTime now) {
    return mapper.offlineDue(now);
  }
}
