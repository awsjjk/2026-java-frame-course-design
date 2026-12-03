package com.petcare.clinic;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.petcare.clinic.model.dto.ClinicRequests.*;
import com.petcare.clinic.model.entity.*;
import com.petcare.clinic.model.vo.MedicalRecordDetail;
import com.petcare.clinic.service.*;
import com.petcare.common.context.UserContext;
import com.petcare.common.exception.BizException;
import com.petcare.common.util.JwtUtil;
import com.petcare.config.*;
import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import javax.sql.DataSource;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringJUnitWebConfig(
    classes = {SpringConfig.class, SpringMvcConfig.class, ModuleBIntegrationTest.TestPorts.class})
class ModuleBIntegrationTest {
  @Configuration
  public static class TestPorts {
    @Bean
    @Primary
    public TestFinance clinicTestFinance(DataSource ds) {
      return new TestFinance(ds);
    }
  }

  /** 只在测试中提供，不实现或写入 D 模块表；用探针检查跨服务事务回滚。 */
  static class TestFinance implements ClinicFinancePort {
    final JdbcTemplate jdbc;
    boolean failBill;
    boolean nullSnapshot;

    TestFinance(DataSource ds) {
      jdbc = new JdbcTemplate(ds);
    }

    public ItemSnapshot deductStockForPrescription(
        Long item, Integer qty, Long emr, Long operator) {
      jdbc.update("INSERT INTO clinic_tx_probe(label) VALUES (?)", "stock");
      if (item == 999L) throw new BizException(50002, "测试库存不足");
      return nullSnapshot ? null : new ItemSnapshot("测试药品", new BigDecimal("12.50"));
    }

    public void createClinicBill(Long owner, Long emr, List<Fee> fees) {
      jdbc.update("INSERT INTO clinic_tx_probe(label) VALUES (?)", "bill");
      if (failBill) throw new BizException(50005, "测试账单失败");
      assertEquals("门诊诊疗费", fees.get(0).feeName);
    }
  }

  @Autowired DataSource ds;
  @Autowired ClinicService service;
  @Autowired TestFinance finance;
  @Autowired WebApplicationContext wac;
  JdbcTemplate jdbc;
  MockMvc mvc;

  @BeforeEach
  void setup() throws Exception {
    jdbc = new JdbcTemplate(ds);
    mvc = MockMvcBuilders.webAppContextSetup(wac).build();
    for (String table :
        List.of(
            "prescription_item",
            "medical_record",
            "clinic_appointment",
            "doctor_schedule",
            "clinic_tx_probe")) jdbc.execute("DROP TABLE IF EXISTS " + table);
    try (Connection c = ds.getConnection()) {
      ScriptUtils.executeSqlScript(c, new ClassPathResource("sql/schema-h2.sql"));
      ScriptUtils.executeSqlScript(c, new ClassPathResource("clinic/schema-b.sql"));
    }
    jdbc.execute("CREATE TABLE clinic_tx_probe(label VARCHAR(32))");
    finance.failBill = false;
    finance.nullSnapshot = false;
    for (int i = 1; i <= 5; i++)
      jdbc.update(
          "INSERT INTO sys_user(user_id,role_id,username,password_hash,real_name,phone)"
              + " VALUES(?,?,?,?,?,?)",
          i,
          i == 1 ? 1 : i == 2 ? 3 : i == 3 || i == 5 ? 2 : 4,
          "u" + i,
          "unused",
          "用户" + i,
          "1380000000" + i);
    jdbc.update(
        "INSERT INTO sys_user(user_id,role_id,username,password_hash,real_name,phone)"
            + " VALUES(6,4,'owner2','unused','另一个宠主','13800000006')");
    jdbc.update("INSERT INTO pet_profile(pet_id,owner_id,pet_name,species) VALUES(1,4,'猫咪','猫')");
    jdbc.update("INSERT INTO pet_profile(pet_id,owner_id,pet_name,species) VALUES(2,6,'狗狗','狗')");
  }

  @AfterEach
  void clear() {
    UserContext.clear();
  }

  void login(long id, String role) {
    UserContext.set(new UserContext.LoginUser(id, "u" + id, role));
  }

  DoctorSchedule schedule(int quota) {
    login(2, "STAFF");
    Schedule s = new Schedule();
    s.doctorId = 3L;
    s.workDate = LocalDate.now().plusDays(1);
    s.timeSlot = 1;
    s.consultFee = new BigDecimal("30.00");
    s.totalQuota = quota;
    return service.createSchedule(s);
  }

  Appointment request(long schedule) {
    Appointment a = new Appointment();
    a.scheduleId = schedule;
    a.petId = 1L;
    a.ownerId = 4L;
    a.chiefComplaint = "食欲不振";
    return a;
  }

  ClinicAppointment book(long schedule) {
    login(4, "OWNER");
    return service.createAppointment(request(schedule));
  }

  Record record(long appt) {
    Record r = new Record();
    r.apptId = appt;
    r.diagnosis = "胃部不适";
    r.treatmentPlan = "观察治疗";
    Prescription p = new Prescription();
    p.itemId = 10L;
    p.quantity = 2;
    p.dosageInstruction = "每日一次";
    r.prescriptions.add(p);
    return r;
  }

  int count(String table) {
    return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
  }

  @Test
  void scheduleFiltersDuplicateAndStatus() {
    DoctorSchedule s = schedule(2);
    assertEquals(30001, assertThrows(BizException.class, () -> schedule(2)).getCode());
    assertEquals(1, service.listSchedules(3L, null, null, true, 1, 10).getTotal());
    service.scheduleStatus(s.getScheduleId(), 0);
    assertEquals(0, service.listSchedules(null, null, null, true, 1, 10).getTotal());
    login(4, "OWNER");
    assertEquals(
        30002,
        assertThrows(
                BizException.class, () -> service.createAppointment(request(s.getScheduleId())))
            .getCode());
    assertEquals(0, count("clinic_appointment"));
  }

  @Test
  void cancelOnlyOnceAndOwnerIsolation() {
    long id = schedule(1).getScheduleId();
    ClinicAppointment a = book(id);
    assertEquals(1, service.listAppointments(null, 1, 10).getTotal());
    login(6, "OWNER");
    assertEquals(0, service.listAppointments(null, 1, 10).getTotal());
    assertThrows(BizException.class, () -> service.cancel(a.getApptId(), ""));
    login(4, "OWNER");
    service.cancel(a.getApptId(), "改期");
    assertThrows(BizException.class, () -> service.cancel(a.getApptId(), "重复"));
    assertEquals(
        1, jdbc.queryForObject("SELECT remaining_quota FROM doctor_schedule", Integer.class));
  }

  @Test
  void lastQuotaCannotBeOversold() throws Exception {
    long id = schedule(1).getScheduleId();
    ExecutorService pool = Executors.newFixedThreadPool(6);
    AtomicInteger wins = new AtomicInteger();
    CountDownLatch start = new CountDownLatch(1);
    List<Future<?>> futures = new ArrayList<>();
    try {
      for (int i = 0; i < 6; i++)
        futures.add(
            pool.submit(
                () -> {
                  try {
                    start.await();
                    login(4, "OWNER");
                    service.createAppointment(request(id));
                    wins.incrementAndGet();
                  } catch (BizException e) {
                    assertEquals(30002, e.getCode());
                  } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(e);
                  } finally {
                    UserContext.clear();
                  }
                }));
      start.countDown();
      for (Future<?> f : futures) f.get(15, TimeUnit.SECONDS);
    } finally {
      pool.shutdownNow();
    }
    assertEquals(1, wins.get());
    assertEquals(1, count("clinic_appointment"));
    assertEquals(
        0, jdbc.queryForObject("SELECT remaining_quota FROM doctor_schedule", Integer.class));
  }

  @Test
  void doctorOwnershipSuccessfulRecordAndPrivacy() {
    ClinicAppointment a = book(schedule(2).getScheduleId());
    login(5, "DOCTOR");
    assertEquals(0, service.listAppointments(null, 1, 10).getTotal());
    assertThrows(BizException.class, () -> service.call(a.getApptId()));
    login(3, "DOCTOR");
    service.call(a.getApptId());
    MedicalRecordDetail m = service.submit(record(a.getApptId()));
    assertEquals(1, m.getPrescriptions().size());
    assertEquals(new BigDecimal("12.50"), m.getPrescriptions().get(0).getUnitPriceSnapshot());
    assertEquals(2, jdbc.queryForObject("SELECT status FROM clinic_appointment", Integer.class));
    assertEquals(
        30004,
        assertThrows(BizException.class, () -> service.submit(record(a.getApptId()))).getCode());
    login(6, "OWNER");
    assertThrows(BizException.class, () -> service.detail(m.getEmrId()));
    assertThrows(BizException.class, () -> service.history(1L));
    login(4, "OWNER");
    assertEquals(1, service.history(1L).size());
    assertEquals(1, service.detail(m.getEmrId()).getPrescriptions().size());
  }

  @Test
  void billFailureRollsBackRecordPrescriptionAndExternalWrites() {
    ClinicAppointment a = book(schedule(1).getScheduleId());
    login(3, "DOCTOR");
    service.call(a.getApptId());
    finance.failBill = true;
    assertThrows(BizException.class, () -> service.submit(record(a.getApptId())));
    assertEquals(0, count("medical_record"));
    assertEquals(0, count("prescription_item"));
    assertEquals(0, count("clinic_tx_probe"));
    assertEquals(1, jdbc.queryForObject("SELECT status FROM clinic_appointment", Integer.class));
  }

  @Test
  void laterDrugFailureRollsBackEarlierDeduction() {
    ClinicAppointment a = book(schedule(1).getScheduleId());
    login(3, "DOCTOR");
    service.call(a.getApptId());
    Record r = record(a.getApptId());
    Prescription p = new Prescription();
    p.itemId = 999L;
    p.quantity = 1;
    p.dosageInstruction = "遵医嘱";
    r.prescriptions.add(p);
    assertEquals(50002, assertThrows(BizException.class, () -> service.submit(r)).getCode());
    assertEquals(0, count("medical_record"));
    assertEquals(0, count("prescription_item"));
    assertEquals(0, count("clinic_tx_probe"));
  }

  @Test
  void httpValidationRolesAndFrontDeskBooking() throws Exception {
    String owner = JwtUtil.generateToken(4L, "u4", "OWNER"),
        staff = JwtUtil.generateToken(2L, "u2", "STAFF");
    assertCode(10002, mvc.perform(get("/api/schedules")).andReturn());
    assertCode(
        10003,
        mvc.perform(
                post("/api/schedules")
                    .header("Authorization", "Bearer " + owner)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{}"))
            .andReturn());
    assertCode(
        10001,
        mvc.perform(
                post("/api/schedules")
                    .header("Authorization", "Bearer " + staff)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{}"))
            .andReturn());
    long id = schedule(1).getScheduleId();
    assertCode(
        10001,
        mvc.perform(get("/api/schedules?pageSize=0").header("Authorization", "Bearer " + owner))
            .andReturn());
    assertCode(
        200,
        mvc.perform(
                post("/api/appointments")
                    .header("Authorization", "Bearer " + staff)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"scheduleId\":"
                            + id
                            + ",\"petId\":1,\"ownerId\":4,\"chiefComplaint\":\"食欲不振\"}"))
            .andReturn());
    assertCode(
        200,
        mvc.perform(get("/api/appointments").header("Authorization", "Bearer " + owner))
            .andReturn());
  }

  @Test
  void missingFinanceFailsBeforeWritingMedicalRecord() {
    ClinicAppointment a = book(schedule(1).getScheduleId());
    login(3, "DOCTOR");
    service.call(a.getApptId());
    org.springframework.beans.factory.support.DefaultListableBeanFactory empty =
        new org.springframework.beans.factory.support.DefaultListableBeanFactory();
    ClinicService isolated =
        new ClinicService(
            wac.getBean(com.petcare.clinic.mapper.DoctorScheduleMapper.class),
            wac.getBean(com.petcare.clinic.mapper.ClinicAppointmentMapper.class),
            wac.getBean(com.petcare.clinic.mapper.MedicalRecordMapper.class),
            wac.getBean(com.petcare.clinic.mapper.PrescriptionItemMapper.class),
            wac.getBean(com.petcare.clinic.mapper.ClinicQueryMapper.class),
            wac.getBean(com.petcare.user.service.UserFacadeService.class),
            empty.getBeanProvider(ClinicFinancePort.class));
    assertEquals(
        10005,
        assertThrows(BizException.class, () -> isolated.submit(record(a.getApptId()))).getCode());
    assertEquals(0, count("medical_record"));
    assertEquals(0, count("prescription_item"));
    assertEquals(1, jdbc.queryForObject("SELECT status FROM clinic_appointment", Integer.class));
  }

  @Test
  void ownerCannotSpoofOwnerIdOrBookAnotherPet() {
    long id = schedule(2).getScheduleId();
    login(4, "OWNER");
    Appointment req = request(id);
    req.ownerId = 6L;
    req.petId = 2L;
    assertEquals(
        20004, assertThrows(BizException.class, () -> service.createAppointment(req)).getCode());
    assertEquals(
        2, jdbc.queryForObject("SELECT remaining_quota FROM doctor_schedule", Integer.class));
    req.petId = 1L;
    assertEquals(4L, service.createAppointment(req).getOwnerId());
  }

  @Test
  void concurrentCancelReturnsQuotaExactlyOnce() throws Exception {
    long id = schedule(1).getScheduleId();
    ClinicAppointment a = book(id);
    ExecutorService pool = Executors.newFixedThreadPool(4);
    AtomicInteger wins = new AtomicInteger();
    CountDownLatch start = new CountDownLatch(1);
    List<Future<?>> jobs = new ArrayList<>();
    try {
      for (int i = 0; i < 4; i++)
        jobs.add(
            pool.submit(
                () -> {
                  try {
                    start.await();
                    login(4, "OWNER");
                    service.cancel(a.getApptId(), "改期");
                    wins.incrementAndGet();
                  } catch (BizException e) {
                    assertEquals(30003, e.getCode());
                  } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(e);
                  } finally {
                    UserContext.clear();
                  }
                }));
      start.countDown();
      for (Future<?> job : jobs) job.get(15, TimeUnit.SECONDS);
    } finally {
      pool.shutdownNow();
    }
    assertEquals(1, wins.get());
    assertEquals(
        1, jdbc.queryForObject("SELECT remaining_quota FROM doctor_schedule", Integer.class));
  }

  @Test
  void queriesUseConsistentDateFormats() throws Exception {
    DoctorSchedule schedule = schedule(2);
    ClinicAppointment a = book(schedule.getScheduleId());
    assertTrue(a.getApptNo().matches("AP\\d{18}"));
    jdbc.update(
        "UPDATE clinic_appointment SET created_at=TIMESTAMP '2026-12-03 09:22:34' WHERE appt_id=?",
        a.getApptId());
    String token = JwtUtil.generateToken(4L, "u4", "OWNER");
    com.fasterxml.jackson.databind.ObjectMapper json =
        new com.fasterxml.jackson.databind.ObjectMapper();
    MvcResult schedules =
        mvc.perform(get("/api/schedules").header("Authorization", "Bearer " + token)).andReturn();
    assertCode(200, schedules);
    assertEquals(
        schedule.getWorkDate().toString(),
        json.readTree(
                schedules.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8))
            .at("/data/list/0/workDate")
            .asText());
    MvcResult appointments =
        mvc.perform(get("/api/appointments").header("Authorization", "Bearer " + token))
            .andReturn();
    assertCode(200, appointments);
    assertEquals(
        "2026-12-03 09:22:34",
        json.readTree(
                appointments
                    .getResponse()
                    .getContentAsString(java.nio.charset.StandardCharsets.UTF_8))
            .at("/data/list/0/createdAt")
            .asText());
  }

  @Test
  void duplicateDrugRejectedBeforeWritingOrCharging() {
    ClinicAppointment a = book(schedule(1).getScheduleId());
    login(3, "DOCTOR");
    service.call(a.getApptId());
    Record r = record(a.getApptId());
    r.prescriptions.add(r.prescriptions.get(0));
    assertEquals(10001, assertThrows(BizException.class, () -> service.submit(r)).getCode());
    for (String table : List.of("medical_record", "prescription_item", "clinic_tx_probe"))
      assertEquals(0, count(table));
    assertEquals(1, jdbc.queryForObject("SELECT status FROM clinic_appointment", Integer.class));
  }

  @Test
  void nullInventorySnapshotDoesNotThrowNullPointer() {
    FinanceServiceAdapter adapter =
        new FinanceServiceAdapter(
            (id, qty, emr, operator) -> null,
            request -> {
              throw new AssertionError("不应生成账单");
            });
    assertNull(adapter.deductStockForPrescription(10L, 1, 1L, 3L));
  }

  @Test
  void clinicalTextIsTrimmed() {
    ClinicAppointment a = book(schedule(1).getScheduleId());
    login(3, "DOCTOR");
    service.call(a.getApptId());
    Record r = record(a.getApptId());
    r.doctorAdvice = "  按时复诊  ";
    r.prescriptions.get(0).dosageInstruction = "  每日一次  ";
    MedicalRecordDetail detail = service.submit(r);
    assertEquals("按时复诊", detail.getDoctorAdvice());
    assertEquals("每日一次", detail.getPrescriptions().get(0).getDosageInstruction());
  }

  @Test
  void nullSnapshotReturnsBusinessConflictAndRollsBack() {
    ClinicAppointment appointment = book(schedule(1).getScheduleId());
    login(3, "DOCTOR");
    service.call(appointment.getApptId());
    finance.nullSnapshot = true;
    BizException error =
        assertThrows(BizException.class, () -> service.submit(record(appointment.getApptId())));
    assertEquals(com.petcare.common.constant.BizCode.CONFLICT, error.getCode());
    assertEquals(0, count("medical_record"));
    assertEquals(0, count("prescription_item"));
    assertEquals(0, count("clinic_tx_probe"));
    assertEquals(1, jdbc.queryForObject("SELECT status FROM clinic_appointment", Integer.class));
  }

  void assertCode(int code, MvcResult result) throws Exception {
    assertEquals(
        code,
        new com.fasterxml.jackson.databind.ObjectMapper()
            .readTree(
                result.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8))
            .get("code")
            .asInt());
  }
}
