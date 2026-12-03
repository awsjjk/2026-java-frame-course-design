package com.petcare.clinic.model.vo;

import com.petcare.clinic.model.entity.DoctorSchedule;

public class DoctorScheduleVO extends DoctorSchedule {
  private String doctorName;

  public String getDoctorName() {
    return doctorName;
  }

  public void setDoctorName(String value) {
    this.doctorName = value;
  }
}
