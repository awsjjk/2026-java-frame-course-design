package com.petcare.clinic.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.math.BigDecimal;
import java.time.*;

@TableName("doctor_schedule")
public class DoctorSchedule {
  @TableId(type = IdType.AUTO)
  private Long scheduleId;

  private Long doctorId;
  private LocalDate workDate;
  private Integer timeSlot;
  private BigDecimal consultFee;
  private Integer totalQuota;
  private Integer remainingQuota;
  private Integer status;
  private Integer version;
  private LocalDateTime createdAt;
  private LocalDateTime updatedAt;

  public Long getScheduleId() {
    return scheduleId;
  }

  public void setScheduleId(Long value) {
    this.scheduleId = value;
  }

  public Long getDoctorId() {
    return doctorId;
  }

  public void setDoctorId(Long value) {
    this.doctorId = value;
  }

  public LocalDate getWorkDate() {
    return workDate;
  }

  public void setWorkDate(LocalDate value) {
    this.workDate = value;
  }

  public Integer getTimeSlot() {
    return timeSlot;
  }

  public void setTimeSlot(Integer value) {
    this.timeSlot = value;
  }

  public BigDecimal getConsultFee() {
    return consultFee;
  }

  public void setConsultFee(BigDecimal value) {
    this.consultFee = value;
  }

  public Integer getTotalQuota() {
    return totalQuota;
  }

  public void setTotalQuota(Integer value) {
    this.totalQuota = value;
  }

  public Integer getRemainingQuota() {
    return remainingQuota;
  }

  public void setRemainingQuota(Integer value) {
    this.remainingQuota = value;
  }

  public Integer getStatus() {
    return status;
  }

  public void setStatus(Integer value) {
    this.status = value;
  }

  public Integer getVersion() {
    return version;
  }

  public void setVersion(Integer value) {
    this.version = value;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public void setCreatedAt(LocalDateTime value) {
    this.createdAt = value;
  }

  public LocalDateTime getUpdatedAt() {
    return updatedAt;
  }

  public void setUpdatedAt(LocalDateTime value) {
    this.updatedAt = value;
  }
}
