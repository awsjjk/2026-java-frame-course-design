package com.petcare.boarding.model.dto;

import javax.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * C08 退房入参。
 */
public class BoardingCheckOutDTO {

    @NotNull(message = "实际退房日期不能为空")
    private LocalDate actualCheckoutDate;

    public LocalDate getActualCheckoutDate() { return actualCheckoutDate; }
    public void setActualCheckoutDate(LocalDate value) { this.actualCheckoutDate = value; }
}
