package com.petcare.clinic.service;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petcare.clinic.mapper.*;
import com.petcare.clinic.model.dto.ClinicRequests.*;
import com.petcare.clinic.model.entity.*;
import com.petcare.clinic.model.vo.MedicalRecordDetail;
import com.petcare.common.context.UserContext;
import com.petcare.common.exception.BizException;
import com.petcare.common.result.PageResult;
import com.petcare.user.service.UserFacadeService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;

@Service
public class ClinicService {
    private final DoctorScheduleMapper schedules;
    private final ClinicAppointmentMapper appointments;
    private final MedicalRecordMapper records;
    private final PrescriptionItemMapper prescriptions;
    private final ClinicQueryMapper queries;
    private final UserFacadeService users;
    private final ObjectProvider<ClinicFinancePort> finance;
    public ClinicService(DoctorScheduleMapper s,ClinicAppointmentMapper a,MedicalRecordMapper r,
            PrescriptionItemMapper p,ClinicQueryMapper q,UserFacadeService u,ObjectProvider<ClinicFinancePort> f){
        schedules=s;appointments=a;records=r;prescriptions=p;queries=q;users=u;finance=f;
    }
    private void require(boolean ok,int code,String message){if(!ok)throw new BizException(code,message);}
    private boolean role(String value){return value.equals(UserContext.getRoleCode());}
    private Long actor(){Long id=UserContext.getUserId();require(id!=null,10002,"请先登录");return id;}
    private void roles(String... allowed){actor();require(Arrays.asList(allowed).contains(UserContext.getRoleCode()),10003,"无权限执行此操作");}
    private <T> T present(T value){require(value!=null,10004,"记录不存在");return value;}
    private <T> Page<T> page(long number,long size){require(number>=1 && number<=1000000 && size>=1 && size<=100,10001,"分页参数非法，pageSize 应为 1～100");return new Page<>(number,size);}
    private DoctorSchedule schedule(Long id){return present(schedules.selectById(id));}
    private ClinicAppointment appointment(Long id){return present(appointments.selectById(id));}
    private void doctor(ClinicAppointment a){require(actor().equals(schedule(a.getScheduleId()).getDoctorId()),30005,"只能接诊本人的排班预约");}
    private void owner(ClinicAppointment a){if(role("OWNER"))require(actor().equals(a.getOwnerId()),10003,"不能访问他人的预约");}

    @Transactional(rollbackFor=Exception.class)
    public DoctorSchedule createSchedule(Schedule req){
        roles("STAFF","ADMIN");users.verifyActiveDoctor(req.doctorId);
        require(!req.workDate.isBefore(LocalDate.now()),10001,"不能创建过去的排班");
        DoctorSchedule s=new DoctorSchedule();s.setDoctorId(req.doctorId);s.setWorkDate(req.workDate);
        s.setTimeSlot(req.timeSlot);s.setConsultFee(req.consultFee);s.setTotalQuota(req.totalQuota);
        s.setRemainingQuota(req.totalQuota);s.setStatus(1);s.setVersion(0);
        try{schedules.insert(s);}catch(DuplicateKeyException ex){throw new BizException(30001,"该医生此时段排班已存在");}
        return s;
    }
    public PageResult<Map<String,Object>> listSchedules(Long doctorId,LocalDate start,LocalDate end,boolean available,long n,long size){
        actor();require(start==null || end==null || !end.isBefore(start),10001,"日期范围非法");
        return PageResult.of(queries.schedules(page(n,size),doctorId,start,end,available));
    }
    @Transactional(rollbackFor=Exception.class)
    public void scheduleStatus(Long id,int status){
        roles("STAFF","ADMIN");require(status==0 || status==1,10001,"状态只能为 0 或 1");
        schedule(id);DoctorSchedule update=new DoctorSchedule();update.setScheduleId(id);update.setStatus(status);schedules.updateById(update);
    }
    @Transactional(rollbackFor=Exception.class)
    public ClinicAppointment createAppointment(Appointment req){
        roles("OWNER","STAFF");Long ownerId=role("OWNER")?actor():req.ownerId;
        if(ownerId==null){throw new BizException(10001,"前台代挂号必须提供 ownerId");}
        users.verifyPetOwnership(req.petId,ownerId);
        DoctorSchedule s=schedule(req.scheduleId);users.verifyActiveDoctor(s.getDoctorId());
        require(queries.reserve(req.scheduleId)==1,30002,"剩余号源不足、排班已停诊或已过期");
        ClinicAppointment a=new ClinicAppointment();a.setApptNo("AP"+UUID.randomUUID().toString().replace("-","").substring(0,28));
        a.setScheduleId(req.scheduleId);a.setPetId(req.petId);a.setOwnerId(ownerId);
        a.setChiefComplaint(req.chiefComplaint.trim());a.setStatus(0);a.setCancelReason("");appointments.insert(a);return a;
    }
    public PageResult<Map<String,Object>> listAppointments(Integer status,long n,long size){
        actor();require(status==null || status>=0 && status<=4,10001,"预约状态非法");
        return PageResult.of(queries.appointments(page(n,size),role("OWNER")?actor():null,role("DOCTOR")?actor():null,status));
    }
    @Transactional(rollbackFor=Exception.class)
    public void cancel(Long id,String reason){
        roles("OWNER","STAFF","ADMIN");ClinicAppointment a=appointment(id);owner(a);
        require(queries.cancel(id,reason==null?"":reason)==1,30003,"仅待就诊预约可取消，请勿重复退号");
        require(queries.release(a.getScheduleId())==1,10005,"号源返还失败，请重试");
    }
    @Transactional(rollbackFor=Exception.class)
    public void call(Long id){
        roles("DOCTOR");ClinicAppointment a=appointment(id);doctor(a);
        require(queries.transition(id,0,1)==1,30003,"仅待就诊预约可以叫号");
    }
    @Transactional(rollbackFor=Exception.class)
    public MedicalRecordDetail submit(Record req){
        roles("DOCTOR");ClinicAppointment a=present(queries.lockAppointment(req.apptId));doctor(a);
        require(records.selectCount(new LambdaQueryWrapper<MedicalRecord>().eq(MedicalRecord::getApptId,req.apptId))==0,30004,"该预约已生成病历");
        require(a.getStatus()==1,30003,"预约必须处于就诊中");
        ClinicFinancePort port=finance.getIfAvailable();
        require(port!=null,30006,"库存与账单服务尚未接入，病历处方未保存，请联系 D 模块同学联调");
        MedicalRecord m=new MedicalRecord();m.setApptId(a.getApptId());m.setPetId(a.getPetId());m.setDoctorId(actor());
        m.setDiagnosis(req.diagnosis.trim());m.setTreatmentPlan(req.treatmentPlan.trim());
        m.setDoctorAdvice(req.doctorAdvice==null?"":req.doctorAdvice);m.setVisitTime(LocalDateTime.now());records.insert(m);
        List<ClinicFinancePort.Fee> fees=new ArrayList<>();
        fees.add(new ClinicFinancePort.Fee(null,"门诊诊疗费",schedule(a.getScheduleId()).getConsultFee(),1));
        // 固定加锁顺序，降低多个处方同时扣减不同药品造成死锁的概率。
        List<Prescription> items=new ArrayList<>(req.prescriptions);items.sort(Comparator.comparing(x->x.itemId));
        for(Prescription item:items){
            ClinicFinancePort.ItemSnapshot snapshot=port.deductStockForPrescription(item.itemId,item.quantity,m.getEmrId(),actor());
            require(snapshot!=null && snapshot.itemName!=null && snapshot.unitPrice!=null && snapshot.unitPrice.signum()>=0,30006,"库存服务返回的药品快照无效");
            PrescriptionItem p=new PrescriptionItem();p.setEmrId(m.getEmrId());p.setItemId(item.itemId);
            p.setItemNameSnapshot(snapshot.itemName);p.setUnitPriceSnapshot(snapshot.unitPrice);p.setQuantity(item.quantity);
            p.setDosageInstruction(item.dosageInstruction);prescriptions.insert(p);
            fees.add(new ClinicFinancePort.Fee(item.itemId,snapshot.itemName,snapshot.unitPrice,item.quantity));
        }
        port.createClinicBill(a.getOwnerId(),m.getEmrId(),fees);
        require(queries.transition(a.getApptId(),1,2)==1,30003,"预约状态已改变");return queries.detail(m.getEmrId());
    }
    public MedicalRecordDetail detail(Long id){
        actor();MedicalRecordDetail m=present(queries.detail(id));owner(appointment(m.getApptId()));return m;
    }
    public List<MedicalRecord> history(Long petId){
        actor();if(role("OWNER"))users.verifyPetOwnership(petId,actor());
        return records.selectList(new LambdaQueryWrapper<MedicalRecord>().eq(MedicalRecord::getPetId,petId)
            .orderByDesc(MedicalRecord::getVisitTime).orderByDesc(MedicalRecord::getEmrId));
    }
}
