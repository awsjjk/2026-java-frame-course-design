package com.cms.interact.task;

import com.cms.interact.service.ArticleScheduleService;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ArticleScheduleTask {
  private static final Logger LOG = LoggerFactory.getLogger(ArticleScheduleTask.class);
  private final ArticleScheduleService service;

  public ArticleScheduleTask(ArticleScheduleService service) {
    this.service = service;
  }

  @Scheduled(cron = "*/30 * * * * *", zone = "Asia/Shanghai")
  public void publish() {
    int changed = service.publish(LocalDateTime.now(ZoneId.of("Asia/Shanghai")));
    if (changed > 0) {
      LOG.info("定时发布 {} 篇文章", changed);
    }
  }

  @Scheduled(cron = "0 * * * * *", zone = "Asia/Shanghai")
  public void offline() {
    int changed = service.offline(LocalDateTime.now(ZoneId.of("Asia/Shanghai")));
    if (changed > 0) {
      LOG.info("定时下架 {} 篇文章", changed);
    }
  }
}
