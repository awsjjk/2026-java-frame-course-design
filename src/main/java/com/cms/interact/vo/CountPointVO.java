package com.cms.interact.vo;

import lombok.Data;

@Data
public class CountPointVO {
  private String label;
  private Long value;

  public CountPointVO() {}

  public CountPointVO(String label, Long value) {
    this.label = label;
    this.value = value;
  }
}
