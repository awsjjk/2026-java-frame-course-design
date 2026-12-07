package com.cms.interact.service;

import com.cms.common.exception.BusinessException;
import com.cms.interact.mapper.InteractMapper;
import com.cms.interact.vo.*;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {
  private final InteractMapper mapper;

  public DashboardService(InteractMapper mapper) {
    this.mapper = mapper;
  }

  @Transactional(readOnly = true)
  public DashboardStatsVO stats(int days) {
    if (days != 7 && days != 30) {
      throw new BusinessException("统计周期仅支持 7 或 30 天");
    }
    LocalDate today = LocalDate.now(ZoneId.of("Asia/Shanghai"));
    LocalDate start = today.minusDays(days - 1);
    DashboardStatsVO stats =
        mapper.counters(today.atStartOfDay(), today.plusDays(1).atStartOfDay());
    stats.setDays(days);
    stats.setTrend(
        fillTrend(
            start, days, mapper.trend(start.atStartOfDay(), today.plusDays(1).atStartOfDay())));
    stats.setCategories(mapper.categories());
    stats.setHotArticles(mapper.hotArticles());
    return stats;
  }

  static List<CountPointVO> fillTrend(LocalDate start, int days, List<CountPointVO> source) {
    Map<String, Long> counts = new HashMap<>();
    source.forEach(point -> counts.put(point.getLabel(), point.getValue()));
    List<CountPointVO> result = new ArrayList<>();
    for (int i = 0; i < days; i++) {
      String date = start.plusDays(i).toString();
      result.add(new CountPointVO(date, counts.getOrDefault(date, 0L)));
    }
    return result;
  }
}
