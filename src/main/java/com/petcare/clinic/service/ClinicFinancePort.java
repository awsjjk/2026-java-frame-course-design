package com.petcare.clinic.service;

import java.math.BigDecimal;
import java.util.List;

/** B 模块出站接口。B 内部的 FinanceServiceAdapter 调用 D 的公开接口；必须参加 B 的事务，禁止独立提交。 */
public interface ClinicFinancePort {
  ItemSnapshot deductStockForPrescription(
      Long itemId, Integer quantity, Long emrId, Long operatorId);

  void createClinicBill(Long ownerId, Long emrId, List<Fee> details);

  class ItemSnapshot {
    public final String itemName;
    public final BigDecimal unitPrice;

    public ItemSnapshot(String name, BigDecimal price) {
      itemName = name;
      unitPrice = price;
    }
  }

  class Fee {
    public final Long itemId;
    public final String feeName;
    public final BigDecimal unitPrice;
    public final Integer quantity;

    public Fee(Long id, String name, BigDecimal price, Integer qty) {
      itemId = id;
      feeName = name;
      unitPrice = price;
      quantity = qty;
    }

    public BigDecimal getSubtotalAmount() {
      return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
  }
}
