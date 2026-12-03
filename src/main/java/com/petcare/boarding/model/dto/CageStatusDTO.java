package com.petcare.boarding.model.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

/**
 * C03 笼位状态调整入参。入住中（2）只能由入住/退房流程自动流转，不接受手工传入。
 */
public class CageStatusDTO {

    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态取值0~3")
    @Max(value = 3, message = "状态取值0~3")
    private Integer status;

    public Integer getStatus() { return status; }
    public void setStatus(Integer value) { this.status = value; }
}
