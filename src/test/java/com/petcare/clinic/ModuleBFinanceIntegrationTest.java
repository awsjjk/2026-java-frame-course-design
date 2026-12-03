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
import javax.sql.DataSource;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringJUnitWebConfig(classes = {SpringConfig.class, SpringMvcConfig.class})
class ModuleBFinanceIntegrationTest {
  @Autowired DataSource ds;
  @Autowired ClinicService service;
  @Autowired WebApplicationContext wac;
  JdbcTemplate jdbc;
  MockMvc mvc;

  @BeforeEach
  void setup() throws Exception {
    jdbc = new JdbcTemplate(ds);
    mvc = MockMvcBuilders.webAppContextSetup(wac).build();
    for (String table :
        List.of("prescription_item", "medical_record", "clinic_appointment", "doctor_schedule"))
      jdbc.execute("DROP TABLE IF EXISTS " + table);
    try (Connection c = ds.getConnection()) {
      ScriptUtils.executeSqlScript(c, new ClassPathResource("sql/schema-h2.sql"));
      ScriptUtils.executeSqlScript(c, new ClassPathResource("clinic/schema-b.sql"));
      ScriptUtils.executeSqlScript(c, new ClassPathResource("sql/schema-h2-finance.sql"));
    }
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

  void seedMedicine(long id, int stock) {
    jdbc.update(
        "INSERT INTO"
            + " inventory_item(item_id,sku_code,item_name,category,spec,unit,unit_price,stock_qty,warning_threshold,status,is_deleted,version)"
            + " VALUES(?,?,?,1,'盒','盒',12.50,?,1,1,0,0)",
        id,
        "SKU" + id,
        "测试药品" + id,
        stock);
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
  void realServicesCreatePrescriptionStockLogAndBill() {
    seedMedicine(10, 10);
    ClinicAppointment a = book(schedule(2).getScheduleId());
    login(3, "DOCTOR");
    service.call(a.getApptId());
    MedicalRecordDetail m = service.submit(record(a.getApptId()));
    assertEquals(1, m.getPrescriptions().size());
    assertEquals(new BigDecimal("12.50"), m.getPrescriptions().get(0).getUnitPriceSnapshot());
    assertEquals(
        8,
        jdbc.queryForObject(
            "SELECT stock_qty FROM inventory_item WHERE item_id=10", Integer.class));
    assertEquals(1, count("stock_log"));
    assertEquals(-2, jdbc.queryForObject("SELECT change_qty FROM stock_log", Integer.class));
    assertEquals(m.getEmrId(), jdbc.queryForObject("SELECT ref_biz_id FROM stock_log", Long.class));
    assertEquals(1, count("bill_order"));
    assertEquals(2, count("bill_detail"));
    assertEquals(
        new BigDecimal("55.00"),
        jdbc.queryForObject("SELECT total_amount FROM bill_order", BigDecimal.class));
    assertEquals(m.getEmrId(), jdbc.queryForObject("SELECT biz_id FROM bill_order", Long.class));
    assertEquals(1, jdbc.queryForObject("SELECT biz_type FROM bill_order", Integer.class));
    assertEquals(4L, jdbc.queryForObject("SELECT owner_id FROM bill_order", Long.class));
    assertEquals(2, jdbc.queryForObject("SELECT status FROM clinic_appointment", Integer.class));
    assertEquals(
        30004,
        assertThrows(BizException.class, () -> service.submit(record(a.getApptId()))).getCode());
    assertEquals(1, count("bill_order"));
    assertEquals(8, jdbc.queryForObject("SELECT stock_qty FROM inventory_item", Integer.class));
  }

  @Test
  void actualInsufficientStockRollsBackEarlierDrugAndRecord() {
    seedMedicine(10, 10);
    seedMedicine(20, 0);
    ClinicAppointment a = book(schedule(1).getScheduleId());
    login(3, "DOCTOR");
    service.call(a.getApptId());
    Record r = record(a.getApptId());
    Prescription p = new Prescription();
    p.itemId = 20L;
    p.quantity = 1;
    p.dosageInstruction = "每日一次";
    r.prescriptions.add(p);
    assertEquals(50002, assertThrows(BizException.class, () -> service.submit(r)).getCode());
    assertEquals(
        10,
        jdbc.queryForObject(
            "SELECT stock_qty FROM inventory_item WHERE item_id=10", Integer.class));
    for (String table :
        List.of("medical_record", "prescription_item", "stock_log", "bill_order", "bill_detail"))
      assertEquals(0, count(table), table);
    assertEquals(1, jdbc.queryForObject("SELECT status FROM clinic_appointment", Integer.class));
  }

  @Test
  void actualDuplicateBillRollsBackStockAndMedicalRecord() {
    seedMedicine(10, 10);
    ClinicAppointment a = book(schedule(1).getScheduleId());
    login(3, "DOCTOR");
    service.call(a.getApptId());
    // 空病历表首个自增 ID 为 1；预置冲突账单，触发真实 D 服务的幂等失败。
    jdbc.update(
        "INSERT INTO"
            + " bill_order(bill_no,owner_id,biz_type,biz_id,total_amount,pay_status,pay_method)"
            + " VALUES('EXISTING',4,1,1,30,0,0)");
    assertEquals(
        50005,
        assertThrows(BizException.class, () -> service.submit(record(a.getApptId()))).getCode());
    assertEquals(10, jdbc.queryForObject("SELECT stock_qty FROM inventory_item", Integer.class));
    assertEquals(0, count("medical_record"));
    assertEquals(0, count("prescription_item"));
    assertEquals(0, count("stock_log"));
    assertEquals(1, count("bill_order"));
    assertEquals(0, count("bill_detail"));
    assertEquals(1, jdbc.queryForObject("SELECT status FROM clinic_appointment", Integer.class));
  }

  @Test
  void emptyPrescriptionStillCreatesConsultationBill() {
    ClinicAppointment a = book(schedule(1).getScheduleId());
    login(3, "DOCTOR");
    service.call(a.getApptId());
    Record r = record(a.getApptId());
    r.prescriptions.clear();
    service.submit(r);
    assertEquals(1, count("medical_record"));
    assertEquals(0, count("prescription_item"));
    assertEquals(0, count("stock_log"));
    assertEquals(1, count("bill_detail"));
    assertEquals(
        new BigDecimal("30.00"),
        jdbc.queryForObject("SELECT total_amount FROM bill_order", BigDecimal.class));
  }

  @Test
  void offShelfDrugDoesNotLeavePartialVisit() {
    seedMedicine(10, 10);
    jdbc.update("UPDATE inventory_item SET status=0 WHERE item_id=10");
    ClinicAppointment a = book(schedule(1).getScheduleId());
    login(3, "DOCTOR");
    service.call(a.getApptId());
    assertEquals(
        50003,
        assertThrows(BizException.class, () -> service.submit(record(a.getApptId()))).getCode());
    assertEquals(10, jdbc.queryForObject("SELECT stock_qty FROM inventory_item", Integer.class));
    assertEquals(0, count("medical_record"));
    assertEquals(0, count("prescription_item"));
    assertEquals(0, count("bill_order"));
    assertEquals(1, jdbc.queryForObject("SELECT status FROM clinic_appointment", Integer.class));
  }

  @Test
  void missingDrugDoesNotLeavePartialVisit() {
    ClinicAppointment a = book(schedule(1).getScheduleId());
    login(3, "DOCTOR");
    service.call(a.getApptId());
    assertEquals(
        10004,
        assertThrows(BizException.class, () -> service.submit(record(a.getApptId()))).getCode());
    assertEquals(0, count("medical_record"));
    assertEquals(0, count("prescription_item"));
    assertEquals(0, count("stock_log"));
    assertEquals(0, count("bill_order"));
    assertEquals(1, jdbc.queryForObject("SELECT status FROM clinic_appointment", Integer.class));
  }

  @Test
  void realHttpSubmissionAndOwnerBillPayment() throws Exception {
    seedMedicine(10, 10);
    ClinicAppointment a = book(schedule(1).getScheduleId());
    String doctorToken = JwtUtil.generateToken(3L, "u3", "DOCTOR");
    String ownerToken = JwtUtil.generateToken(4L, "u4", "OWNER");
    MvcResult called =
        mvc.perform(
                put("/api/appointments/" + a.getApptId() + "/call")
                    .header("Authorization", "Bearer " + doctorToken))
            .andReturn();
    assertEquals(
        200,
        new com.fasterxml.jackson.databind.ObjectMapper()
            .readTree(
                called.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8))
            .get("code")
            .asInt());
    String body =
        "{\"apptId\":"
            + a.getApptId()
            + ",\"diagnosis\":\"胃部不适\",\"treatmentPlan\":\"观察治疗\","
            + "\"prescriptions\":[{\"itemId\":10,\"quantity\":2,\"dosageInstruction\":\"每日一次\"}]}";
    MvcResult result =
        mvc.perform(
                post("/api/medical-records")
                    .header("Authorization", "Bearer " + doctorToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body))
            .andReturn();
    com.fasterxml.jackson.databind.ObjectMapper json =
        new com.fasterxml.jackson.databind.ObjectMapper();
    assertEquals(
        200,
        json.readTree(
                result.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8))
            .get("code")
            .asInt());
    assertEquals(8, jdbc.queryForObject("SELECT stock_qty FROM inventory_item", Integer.class));
    Long billId = jdbc.queryForObject("SELECT bill_id FROM bill_order", Long.class);
    MvcResult bill =
        mvc.perform(get("/api/bills/" + billId).header("Authorization", "Bearer " + ownerToken))
            .andReturn();
    assertEquals(
        200,
        json.readTree(
                bill.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8))
            .get("code")
            .asInt());
    MvcResult paid =
        mvc.perform(
                post("/api/bills/" + billId + "/pay")
                    .header("Authorization", "Bearer " + ownerToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"payMethod\":1}"))
            .andReturn();
    assertEquals(
        200,
        json.readTree(
                paid.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8))
            .get("code")
            .asInt());
    assertEquals(1, jdbc.queryForObject("SELECT pay_status FROM bill_order", Integer.class));
    assertEquals(
        new BigDecimal("55.00"),
        jdbc.queryForObject("SELECT total_amount FROM bill_order", BigDecimal.class));
  }
}
