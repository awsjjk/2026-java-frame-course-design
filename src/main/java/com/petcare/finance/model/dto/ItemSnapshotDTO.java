package com.petcare.finance.model.dto;

import java.math.BigDecimal;

/**
 * 处方扣库存后返回的药品快照（模块 D 冻结契约，供模块 B 写入 prescription_item）
 */
public class ItemSnapshotDTO {

    private Long itemId;
    private String itemName;
    private BigDecimal unitPrice;
    private Integer stockQtyAfter;

    public ItemSnapshotDTO() {
    }

    public ItemSnapshotDTO(Long itemId, String itemName, BigDecimal unitPrice, Integer stockQtyAfter) {
        this.itemId = itemId;
        this.itemName = itemName;
        this.unitPrice = unitPrice;
        this.stockQtyAfter = stockQtyAfter;
    }

    public Long getItemId() {
        return itemId;
    }

    public void setItemId(Long itemId) {
        this.itemId = itemId;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public Integer getStockQtyAfter() {
        return stockQtyAfter;
    }

    public void setStockQtyAfter(Integer stockQtyAfter) {
        this.stockQtyAfter = stockQtyAfter;
    }
}
