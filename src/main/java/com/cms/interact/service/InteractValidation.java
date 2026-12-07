package com.cms.interact.service;

import com.cms.common.exception.BusinessException;
import java.util.List;
import java.util.Objects;

public final class InteractValidation {
  private InteractValidation() {}

  public static void page(int page, int size) {
    if (page < 1 || page > 1000000 || size < 1 || size > 100) {
      throw new BusinessException("页码必须为 1 至 1000000，每页 1 至 100 条");
    }
  }

  public static String text(String value, int max, String field) {
    if (value == null || value.isBlank() || value.trim().length() > max) {
      throw new BusinessException(field + "不能为空且不能超过 " + max + " 字");
    }
    return value.trim();
  }

  public static List<Long> ids(List<Long> ids) {
    if (ids == null
        || ids.isEmpty()
        || ids.size() > 100
        || ids.stream().anyMatch(x -> x == null || x <= 0)) {
      throw new BusinessException("请选择 1 至 100 条有效记录");
    }
    return ids.stream().filter(Objects::nonNull).distinct().sorted().toList();
  }
}
