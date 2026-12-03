package com.petcare.clinic.model.vo;

import com.petcare.clinic.model.entity.ClinicAppointment;
import java.time.LocalDate;

public class ClinicAppointmentVO extends ClinicAppointment {
  private String petName;

  public String getPetName() {
    return petName;
  }

  public void setPetName(String value) {
    this.petName = value;
  }

  private String ownerName;

  public String getOwnerName() {
    return ownerName;
  }

  public void setOwnerName(String value) {
    this.ownerName = value;
  }

  private Long doctorId;

  public Long getDoctorId() {
    return doctorId;
  }

  public void setDoctorId(Long value) {
    this.doctorId = value;
  }

  private String doctorName;

  public String getDoctorName() {
    return doctorName;
  }

  public void setDoctorName(String value) {
    this.doctorName = value;
  }

  private LocalDate workDate;

  public LocalDate getWorkDate() {
    return workDate;
  }

  public void setWorkDate(LocalDate value) {
    this.workDate = value;
  }

  private Integer timeSlot;

  public Integer getTimeSlot() {
    return timeSlot;
  }

  public void setTimeSlot(Integer value) {
    this.timeSlot = value;
  }

  private Long emrId;

  public Long getEmrId() {
    return emrId;
  }

  public void setEmrId(Long value) {
    this.emrId = value;
  }
}
