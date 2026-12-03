package com.petcare.finance.model.dto;

import javax.validation.Valid;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 统一生成账单入参（模块 D 冻结契约，供模块 B 门诊 / 模块 C 寄养调用）
 */
public class BillCreateRequest {

    /**
     * 付款宠主ID
     */
    @NotNull(message = "付款宠主不能为空")
    private Long ownerId;

    /**
     * 业务来源：1 门诊诊疗（bizId = emr_id）/ 2 宠物寄养（bizId = boarding_order.order_id）
     */
    @NotNull(message = "账单业务来源不能为空")
    @Min(value = 1, message = "账单业务来源枚举非法")
    @Max(value = 2, message = "账单业务来源枚举非法")
    private Integer bizType;

    @NotNull(message = "业务单据ID不能为空")
    private Long bizId;

    @Valid
    @NotEmpty(message = "账单费用明细不能为空")
    private List<BillItemDTO> items;

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

    public Integer getBizType() {
        return bizType;
    }

    public void setBizType(Integer bizType) {
        this.bizType = bizType;
    }

    public Long getBizId() {
        return bizId;
    }

    public void setBizId(Long bizId) {
        this.bizId = bizId;
    }

    public List<BillItemDTO> getItems() {
        return items;
    }

    public void setItems(List<BillItemDTO> items) {
        this.items = items;
    }
}
