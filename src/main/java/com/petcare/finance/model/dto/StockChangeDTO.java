package com.petcare.finance.model.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 入库 / 调减库存入参（D03、D04）
 */
public class StockChangeDTO {

    /**
     * 变动类型：1 采购入库 / 3 盘盈调增 / 4 盘亏报损调减
     */
    @NotNull(message = "变动类型不能为空")
    @Min(value = 1, message = "变动类型枚举非法")
    @Max(value = 5, message = "变动类型枚举非法")
    private Integer changeType;

    @NotNull(message = "变动数量不能为空")
    @Min(value = 1, message = "变动数量必须为正整数")
    private Integer quantity;

    @Size(max = 255, message = "备注长度不能超过255")
    private String remark;

    public Integer getChangeType() {
        return changeType;
    }

    public void setChangeType(Integer changeType) {
        this.changeType = changeType;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
