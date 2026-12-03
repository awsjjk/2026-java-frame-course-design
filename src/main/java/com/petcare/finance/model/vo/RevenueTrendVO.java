package com.petcare.finance.model.vo;

import java.math.BigDecimal;
import java.time.LocalDate;

public class RevenueTrendVO {

    private LocalDate statDate;
    private BigDecimal amount;

    public RevenueTrendVO() {
    }

    public RevenueTrendVO(LocalDate statDate, BigDecimal amount) {
        this.statDate = statDate;
        this.amount = amount;
    }

    public LocalDate getStatDate() {
        return statDate;
    }

    public void setStatDate(LocalDate statDate) {
        this.statDate = statDate;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }
}
