package com.petcare.boarding.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@TableName("boarding_cage")
public class BoardingCage {

    @TableId(value = "cage_id", type = IdType.AUTO)
    private Long cageId;
    private String cageCode;
    private Integer roomType;
    private String suitableSpecies;
    private BigDecimal dailyPrice;
    private Integer status;
    private String description;
    private Integer isDeleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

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
    public Integer getIsDeleted() { return isDeleted; }
    public void setIsDeleted(Integer value) { this.isDeleted = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { this.createdAt = value; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime value) { this.updatedAt = value; }
}
