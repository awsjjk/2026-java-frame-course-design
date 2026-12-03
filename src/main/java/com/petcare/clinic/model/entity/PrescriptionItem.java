package com.petcare.clinic.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.math.BigDecimal;
import java.time.*;

@TableName("prescription_item")
public class PrescriptionItem {
  @TableId(type = IdType.AUTO)
  private Long prescId;

  private Long emrId;
  private Long itemId;
  private String itemNameSnapshot;
  private BigDecimal unitPriceSnapshot;
  private Integer quantity;
  private String dosageInstruction;
  private LocalDateTime createdAt;

  public Long getPrescId() {
    return prescId;
  }

  public void setPrescId(Long value) {
    this.prescId = value;
  }

  public Long getEmrId() {
    return emrId;
  }

  public void setEmrId(Long value) {
    this.emrId = value;
  }

  public Long getItemId() {
    return itemId;
  }

  public void setItemId(Long value) {
    this.itemId = value;
  }

  public String getItemNameSnapshot() {
    return itemNameSnapshot;
  }

  public void setItemNameSnapshot(String value) {
    this.itemNameSnapshot = value;
  }

  public BigDecimal getUnitPriceSnapshot() {
    return unitPriceSnapshot;
  }

  public void setUnitPriceSnapshot(BigDecimal value) {
    this.unitPriceSnapshot = value;
  }

  public Integer getQuantity() {
    return quantity;
  }

  public void setQuantity(Integer value) {
    this.quantity = value;
  }

  public String getDosageInstruction() {
    return dosageInstruction;
  }

  public void setDosageInstruction(String value) {
    this.dosageInstruction = value;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(LocalDateTime value) {
    this.createdAt = value;
  }
}
