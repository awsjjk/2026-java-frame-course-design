package com.petcare.clinic.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.time.*;

@TableName("clinic_appointment")
public class ClinicAppointment {
  @TableId(type = IdType.AUTO)
  private Long apptId;

  private String apptNo;
  private Long scheduleId;
  private Long petId;
  private Long ownerId;
  private String chiefComplaint;
  private Integer status;
  private String cancelReason;
  private LocalDateTime createdAt;
  private LocalDateTime updatedAt;

  public Long getApptId() {
    return apptId;
  }

  public void setApptId(Long value) {
    this.apptId = value;
  }

  public String getApptNo() {
    return apptNo;
  }

  public void setApptNo(String value) {
    this.apptNo = value;
  }

  public Long getScheduleId() {
    return scheduleId;
  }

  public void setScheduleId(Long value) {
    this.scheduleId = value;
  }

  public Long getPetId() {
    return petId;
  }

  public void setPetId(Long value) {
    this.petId = value;
  }

  public Long getOwnerId() {
    return ownerId;
  }

  public void setOwnerId(Long value) {
    this.ownerId = value;
  }

  public String getChiefComplaint() {
    return chiefComplaint;
  }

  public void setChiefComplaint(String value) {
    this.chiefComplaint = value;
  }

  public Integer getStatus() {
    return status;
  }

  public void setStatus(Integer value) {
    this.status = value;
  }

  public String getCancelReason() {
    return cancelReason;
  }

  public void setCancelReason(String value) {
    this.cancelReason = value;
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
