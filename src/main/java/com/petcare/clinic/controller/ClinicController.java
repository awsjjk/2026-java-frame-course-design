package com.petcare.clinic.controller;
import com.petcare.clinic.service.ClinicService;
import com.petcare.clinic.model.dto.ClinicRequests.*;
import com.petcare.clinic.model.entity.*;
import com.petcare.clinic.model.vo.MedicalRecordDetail;
import com.petcare.common.annotation.*;
import com.petcare.common.result.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import javax.validation.Valid;
import java.time.LocalDate;
import java.util.*;
@RestController
@RequestMapping("/api")
public class ClinicController {
    private final ClinicService service;
    public ClinicController(ClinicService service){this.service=service;}
    @PostMapping("/schedules") @RequireRole({"STAFF","ADMIN"}) @AuditLog(module="CLINIC",action="新增排班")
    public Result<DoctorSchedule> createSchedule(@Valid @RequestBody Schedule req){return Result.success(service.createSchedule(req));}
    @GetMapping("/schedules")
    public Result<PageResult<Map<String,Object>>> schedules(
        @RequestParam(value="doctorId",required=false) Long doctorId,
        @RequestParam(value="startDate",required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate start,
        @RequestParam(value="endDate",required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate end,
        @RequestParam(value="onlyAvailable",defaultValue="false") boolean available,
        @RequestParam(value="pageNum",defaultValue="1") long n,@RequestParam(value="pageSize",defaultValue="10") long size){
        return Result.success(service.listSchedules(doctorId,start,end,available,n,size));
    }
    @PutMapping("/schedules/{id}/status") @RequireRole({"STAFF","ADMIN"}) @AuditLog(module="CLINIC",action="排班状态变更")
    public Result<Void> status(@PathVariable("id") Long id,@Valid @RequestBody Status req){service.scheduleStatus(id,req.status);return Result.success();}
    @PostMapping("/appointments") @RequireRole({"OWNER","STAFF"}) @AuditLog(module="CLINIC",action="挂号预约")
    public Result<ClinicAppointment> create(@Valid @RequestBody Appointment req){return Result.success(service.createAppointment(req));}
    @GetMapping("/appointments")
    public Result<PageResult<Map<String,Object>>> appointments(@RequestParam(value="status",required=false) Integer status,
        @RequestParam(value="pageNum",defaultValue="1") long n,@RequestParam(value="pageSize",defaultValue="10") long size){
        return Result.success(service.listAppointments(status,n,size));
    }
    @PutMapping("/appointments/{id}/cancel") @RequireRole({"OWNER","STAFF","ADMIN"}) @AuditLog(module="CLINIC",action="退号")
    public Result<Void> cancel(@PathVariable("id") Long id,@Valid @RequestBody(required=false) Cancel req){service.cancel(id,req==null?"":req.cancelReason);return Result.success();}
    @PutMapping("/appointments/{id}/call") @RequireRole({"DOCTOR"}) @AuditLog(module="CLINIC",action="叫号接诊")
    public Result<Void> call(@PathVariable("id") Long id){service.call(id);return Result.success();}
    @PostMapping("/medical-records") @RequireRole({"DOCTOR"}) @AuditLog(module="CLINIC",action="提交病历处方")
    public Result<MedicalRecordDetail> submit(@Valid @RequestBody Record req){return Result.success(service.submit(req));}
    @GetMapping("/medical-records/{id}")
    public Result<MedicalRecordDetail> detail(@PathVariable("id") Long id){return Result.success(service.detail(id));}
    @GetMapping("/medical-records/pet/{petId}")
    public Result<List<MedicalRecord>> history(@PathVariable("petId") Long petId){return Result.success(service.history(petId));}
}
