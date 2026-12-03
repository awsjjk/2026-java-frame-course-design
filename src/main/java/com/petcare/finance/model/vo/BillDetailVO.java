package com.petcare.finance.model.vo;

import java.util.List;

/**
 * 账单详情（含 bill_detail 费用项列表，用于 resultMap collection 级联映射）
 */
public class BillDetailVO extends BillVO {

    private List<BillDetailItemVO> details;

    public List<BillDetailItemVO> getDetails() {
        return details;
    }

    public void setDetails(List<BillDetailItemVO> details) {
        this.details = details;
    }
}
