package com.petcare.finance.model.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

/**
 * 账单支付入参（D08）
 */
public class BillPayDTO {

    /**
     * 支付方式：1 微信 / 2 支付宝 / 3 现金 / 4 刷卡
     */
    @NotNull(message = "支付方式不能为空")
    @Min(value = 1, message = "支付方式枚举非法")
    @Max(value = 4, message = "支付方式枚举非法")
    private Integer payMethod;

    public Integer getPayMethod() {
        return payMethod;
    }

    public void setPayMethod(Integer payMethod) {
        this.payMethod = payMethod;
    }
}
