package com.petcare.boarding.model.dto;

import java.math.BigDecimal;

/**
 * 模块C 请求模块D 生成寄养账单的入参（跨模块契约，字段与 finance 模块 BillCreateRequest 对齐）。
 */
public class BoardingBillRequest {

    private Long ownerId;
    private Long orderId;
    private String orderNo;
    private String itemName;
    private BigDecimal itemAmount;

    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long value) { this.ownerId = value; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long value) { this.orderId = value; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String value) { this.orderNo = value; }
    public String getItemName() { return itemName; }
    public void setItemName(String value) { this.itemName = value; }
    public BigDecimal getItemAmount() { return itemAmount; }
    public void setItemAmount(BigDecimal value) { this.itemAmount = value; }
}
