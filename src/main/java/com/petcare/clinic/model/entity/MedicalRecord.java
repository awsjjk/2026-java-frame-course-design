package com.petcare.clinic.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import java.time.*;

@TableName("medical_record")
public class MedicalRecord {
  @TableId(type = IdType.AUTO)
  private Long emrId;

  private Long apptId;
  private Long petId;
  private Long doctorId;
  private String diagnosis;
  private String treatmentPlan;
  private String doctorAdvice;
  private LocalDateTime visitTime;
  private LocalDateTime createdAt;
  private LocalDateTime updatedAt;

  public Long getEmrId() {
    return emrId;
  }

  public void setEmrId(Long value) {
    this.emrId = value;
  }

  public Long getApptId() {
    return apptId;
  }

  public void setApptId(Long value) {
    this.apptId = value;
  }

  public Long getPetId() {
    return petId;
  }

  public void setPetId(Long value) {
    this.petId = value;
  }

  public Long getDoctorId() {
    return doctorId;
  }

  public void setDoctorId(Long value) {
    this.doctorId = value;
  }

  public String getDiagnosis() {
    return diagnosis;
  }

  public void setDiagnosis(String value) {
    this.diagnosis = value;
  }

  public String getTreatmentPlan() {
    return treatmentPlan;
  }

  public void setTreatmentPlan(String value) {
    this.treatmentPlan = value;
  }

  public String getDoctorAdvice() {
    return doctorAdvice;
  }

  public void setDoctorAdvice(String value) {
    this.doctorAdvice = value;
  }

  public LocalDateTime getVisitTime() {
    return visitTime;
  }

  public void setVisitTime(LocalDateTime value) {
    this.visitTime = value;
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
