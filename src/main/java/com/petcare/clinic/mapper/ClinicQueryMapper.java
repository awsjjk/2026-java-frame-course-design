package com.petcare.clinic.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petcare.clinic.model.entity.*;
import com.petcare.clinic.model.vo.*;
import java.time.LocalDate;
import org.apache.ibatis.annotations.*;

public interface ClinicQueryMapper {
  IPage<DoctorScheduleVO> schedules(
      Page<DoctorScheduleVO> page,
      @Param("doctorId") Long doctorId,
      @Param("startDate") LocalDate startDate,
      @Param("endDate") LocalDate endDate,
      @Param("onlyAvailable") boolean onlyAvailable);

  IPage<ClinicAppointmentVO> appointments(
      Page<ClinicAppointmentVO> page,
      @Param("ownerId") Long ownerId,
      @Param("doctorId") Long doctorId,
      @Param("status") Integer status);

  @Update(
      "UPDATE doctor_schedule SET remaining_quota=remaining_quota-1,version=version+1 WHERE"
          + " schedule_id=#{id} AND status=1 AND remaining_quota>0 AND work_date>=CURRENT_DATE")
  int reserve(Long id);

  @Update(
      "UPDATE doctor_schedule SET remaining_quota=remaining_quota+1,version=version+1 WHERE"
          + " schedule_id=#{id} AND remaining_quota<total_quota")
  int release(Long id);

  @Update(
      "UPDATE clinic_appointment SET status=3,cancel_reason=#{reason},updated_at=CURRENT_TIMESTAMP"
          + " WHERE appt_id=#{id} AND status=0")
  int cancel(@Param("id") Long id, @Param("reason") String reason);

  @Update(
      "UPDATE clinic_appointment SET status=#{next},updated_at=CURRENT_TIMESTAMP WHERE"
          + " appt_id=#{id} AND status=#{previous}")
  int transition(@Param("id") Long id, @Param("previous") int previous, @Param("next") int next);

  @Select("SELECT * FROM clinic_appointment WHERE appt_id=#{id} FOR UPDATE")
  ClinicAppointment lockAppointment(Long id);

  MedicalRecordDetail detail(Long id);
}
