package com.cms.interact.vo;

import java.util.List;
import lombok.Data;

@Data
public class DashboardStatsVO {
  private long publishedCount;
  private long pendingCount;
  private long totalViews;
  private long todayComments;
  private int days;
  private List<CountPointVO> trend;
  private List<CountPointVO> categories;
  private List<HotArticleVO> hotArticles;
}
