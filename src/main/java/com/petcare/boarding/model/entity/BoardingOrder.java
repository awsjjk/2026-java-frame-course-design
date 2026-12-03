package com.petcare.boarding.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@TableName("boarding_order")
public class BoardingOrder {

    @TableId(value = "order_id", type = IdType.AUTO)
    private Long orderId;
    private String orderNo;
    private Long cageId;
    private Long petId;
    private Long ownerId;
    private LocalDate checkInDate;
    private LocalDate checkOutDate;
    private LocalDate actualCheckoutDate;
    private BigDecimal dailyPriceSnapshot;
    private BigDecimal estimatedAmount;
    private BigDecimal actualAmount;
    private Integer status;
    private String specialNote;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long value) { this.orderId = value; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String value) { this.orderNo = value; }
    public Long getCageId() { return cageId; }
    public void setCageId(Long value) { this.cageId = value; }
    public Long getPetId() { return petId; }
    public void setPetId(Long value) { this.petId = value; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long value) { this.ownerId = value; }
    public LocalDate getCheckInDate() { return checkInDate; }
    public void setCheckInDate(LocalDate value) { this.checkInDate = value; }
    public LocalDate getCheckOutDate() { return checkOutDate; }
    public void setCheckOutDate(LocalDate value) { this.checkOutDate = value; }
    public LocalDate getActualCheckoutDate() { return actualCheckoutDate; }
    public void setActualCheckoutDate(LocalDate value) { this.actualCheckoutDate = value; }
    public BigDecimal getDailyPriceSnapshot() { return dailyPriceSnapshot; }
    public void setDailyPriceSnapshot(BigDecimal value) { this.dailyPriceSnapshot = value; }
    public BigDecimal getEstimatedAmount() { return estimatedAmount; }
    public void setEstimatedAmount(BigDecimal value) { this.estimatedAmount = value; }
    public BigDecimal getActualAmount() { return actualAmount; }
    public void setActualAmount(BigDecimal value) { this.actualAmount = value; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer value) { this.status = value; }
    public String getSpecialNote() { return specialNote; }
    public void setSpecialNote(String value) { this.specialNote = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { this.createdAt = value; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime value) { this.updatedAt = value; }
}
