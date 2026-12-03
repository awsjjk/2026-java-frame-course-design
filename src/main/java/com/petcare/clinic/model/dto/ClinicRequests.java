package com.petcare.clinic.model.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.validation.Valid;
import javax.validation.constraints.*;

/** 请求与数据库实体分离，客户端不能覆盖号源、归属、状态和处方价格。 */
public final class ClinicRequests {
  private ClinicRequests() {}

  public static class Schedule {
    @NotNull @Positive public Long doctorId;
    @NotNull @FutureOrPresent public LocalDate workDate;

    @NotNull
    @Min(1)
    @Max(3)
    public Integer timeSlot;

    @NotNull
    @DecimalMin("0.00")
    @Digits(integer = 8, fraction = 2)
    public BigDecimal consultFee;

    @NotNull
    @Min(1)
    @Max(10000)
    public Integer totalQuota;
  }

  public static class Status {
    @NotNull
    @Min(0)
    @Max(1)
    public Integer status;
  }

  public static class Appointment {
    @NotNull @Positive public Long scheduleId;
    @NotNull @Positive public Long petId;
    @Positive public Long ownerId;

    @NotBlank
    @Size(max = 500)
    public String chiefComplaint;
  }

  public static class Cancel {
    @Size(max = 255)
    public String cancelReason = "";
  }

  public static class Prescription {
    @NotNull @Positive public Long itemId;

    @NotNull
    @Min(1)
    @Max(100000)
    public Integer quantity;

    @NotBlank
    @Size(max = 255)
    public String dosageInstruction;
  }

  public static class Record {
    @NotNull @Positive public Long apptId;

    @NotBlank
    @Size(max = 10000)
    public String diagnosis;

    @NotBlank
    @Size(max = 10000)
    public String treatmentPlan;

    @Size(max = 500)
    public String doctorAdvice = "";

    @NotNull
    @Size(max = 100)
    public List<@NotNull @Valid Prescription> prescriptions = new ArrayList<>();
  }
}
