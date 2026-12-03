package com.petcare.finance.model.dto;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Digits;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 账单费用项（模块 D 冻结契约，供模块 B / C 组装 createBill 入参）
 * <p>
 * itemId 可为空：门诊诊疗费、寄养房费等非药品费用项不关联 inventory_item。
 */
public class BillItemDTO {

    private Long itemId;

    @NotBlank(message = "费用项名称不能为空")
    @Size(max = 128, message = "费用项名称长度不能超过128")
    private String feeName;

    @NotNull(message = "单价不能为空")
    @DecimalMin(value = "0.00", message = "单价不能为负数")
    @Digits(integer = 8, fraction = 2, message = "单价格式非法")
    private BigDecimal unitPrice;

    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量必须大于0")
    private Integer quantity;

    public BillItemDTO() {
    }

    public BillItemDTO(Long itemId, String feeName, BigDecimal unitPrice, Integer quantity) {
        this.itemId = itemId;
        this.feeName = feeName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    public Long getItemId() {
        return itemId;
    }

    public void setItemId(Long itemId) {
        this.itemId = itemId;
    }

    public String getFeeName() {
        return feeName;
    }

    public void setFeeName(String feeName) {
        this.feeName = feeName;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }
}
