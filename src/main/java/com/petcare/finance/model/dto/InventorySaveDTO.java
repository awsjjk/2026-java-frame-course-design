package com.petcare.finance.model.dto;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Digits;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 新增 / 修改药品耗材主数据入参（D01）。
 * <p>
 * 新增时 SKU、品名、分类、单位、单价必填，由 Service 统一校验；
 * 修改时只更新传入的非空字段，便于前端只提交需要变更的价格或上下架状态。
 */
public class InventorySaveDTO {

    @Size(max = 64, message = "SKU 编码长度不能超过64")
    private String skuCode;

    @Size(max = 128, message = "品名长度不能超过128")
    private String itemName;

    @Min(value = 1, message = "分类枚举非法")
    @Max(value = 4, message = "分类枚举非法")
    private Integer category;

    @Size(max = 64, message = "规格长度不能超过64")
    private String spec;

    @Size(max = 16, message = "计量单位长度不能超过16")
    private String unit;

    @DecimalMin(value = "0.00", message = "单价不能为负数")
    @Digits(integer = 8, fraction = 2, message = "单价格式非法")
    private BigDecimal unitPrice;

    @Min(value = 0, message = "预警阈值不能为负数")
    private Integer warningThreshold;

    @Min(value = 0, message = "上下架状态枚举非法")
    @Max(value = 1, message = "上下架状态枚举非法")
    private Integer status;

    public String getSkuCode() {
        return skuCode;
    }

    public void setSkuCode(String skuCode) {
        this.skuCode = skuCode;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public Integer getCategory() {
        return category;
    }

    public void setCategory(Integer category) {
        this.category = category;
    }

    public String getSpec() {
        return spec;
    }

    public void setSpec(String spec) {
        this.spec = spec;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public Integer getWarningThreshold() {
        return warningThreshold;
    }

    public void setWarningThreshold(Integer warningThreshold) {
        this.warningThreshold = warningThreshold;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }
}
