package com.petcare.boarding.model.vo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 笼位展示对象，字段名与前端 pages-boarding.js 保持一致。
 */
public class CageVO {

    private Long cageId;
    private String cageCode;
    private Integer roomType;
    private String suitableSpecies;
    private BigDecimal dailyPrice;
    private Integer status;
    private String description;
    private LocalDateTime createdAt;

    public Long getCageId() { return cageId; }
    public void setCageId(Long value) { this.cageId = value; }
    public String getCageCode() { return cageCode; }
    public void setCageCode(String value) { this.cageCode = value; }
    public Integer getRoomType() { return roomType; }
    public void setRoomType(Integer value) { this.roomType = value; }
    public String getSuitableSpecies() { return suitableSpecies; }
    public void setSuitableSpecies(String value) { this.suitableSpecies = value; }
    public BigDecimal getDailyPrice() { return dailyPrice; }
    public void setDailyPrice(BigDecimal value) { this.dailyPrice = value; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer value) { this.status = value; }
    public String getDescription() { return description; }
    public void setDescription(String value) { this.description = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { this.createdAt = value; }
}
