package com.petcare.boarding.model.vo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 寄养订单展示对象，字段名与前端 pages-boarding.js 保持一致。
 */
public class BoardingOrderVO {

    private Long orderId;
    private String orderNo;
    private Long cageId;
    private String cageCode;
    private Long petId;
    private String petName;
    private Long ownerId;
    private String ownerName;
    private LocalDate checkInDate;
    private LocalDate checkOutDate;
    private LocalDate actualCheckoutDate;
    private BigDecimal dailyPriceSnapshot;
    private BigDecimal estimatedAmount;
    private BigDecimal actualAmount;
    private Integer status;
    private String specialNote;
    private LocalDateTime createdAt;

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long value) { this.orderId = value; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String value) { this.orderNo = value; }
    public Long getCageId() { return cageId; }
    public void setCageId(Long value) { this.cageId = value; }
    public String getCageCode() { return cageCode; }
    public void setCageCode(String value) { this.cageCode = value; }
    public Long getPetId() { return petId; }
    public void setPetId(Long value) { this.petId = value; }
    public String getPetName() { return petName; }
    public void setPetName(String value) { this.petName = value; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long value) { this.ownerId = value; }
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String value) { this.ownerName = value; }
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
}
