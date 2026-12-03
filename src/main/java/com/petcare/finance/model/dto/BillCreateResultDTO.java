package com.petcare.finance.model.dto;

import java.math.BigDecimal;

/**
 * 统一生成账单返回结果（模块 D 冻结契约）
 */
public class BillCreateResultDTO {

    private Long billId;
    private String billNo;
    private BigDecimal totalAmount;

    public BillCreateResultDTO() {
    }

    public BillCreateResultDTO(Long billId, String billNo, BigDecimal totalAmount) {
        this.billId = billId;
        this.billNo = billNo;
        this.totalAmount = totalAmount;
    }

    public Long getBillId() {
        return billId;
    }

    public void setBillId(Long billId) {
        this.billId = billId;
    }

    public String getBillNo() {
        return billNo;
    }

    public void setBillNo(String billNo) {
        this.billNo = billNo;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }
}
