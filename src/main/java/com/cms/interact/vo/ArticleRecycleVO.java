package com.cms.interact.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class ArticleRecycleVO {
  private Long id;
  private String title;
  private String categoryName;
  private String createBy;
  private Integer version;
  private LocalDateTime updateTime;
}
