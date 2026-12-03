package com.petcare.finance;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.common.constant.BizCode;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.exception.BizException;
import com.petcare.common.util.JwtUtil;
import com.petcare.config.SpringConfig;
import com.petcare.config.SpringMvcConfig;
import com.petcare.finance.model.dto.BillCreateRequest;
import com.petcare.finance.model.dto.BillCreateResultDTO;
import com.petcare.finance.model.dto.BillItemDTO;
import com.petcare.finance.model.dto.ItemSnapshotDTO;
import com.petcare.finance.service.BillFacadeService;
import com.petcare.finance.service.BillService;
import com.petcare.finance.service.InventoryFacadeService;
import com.petcare.user.mapper.SysUserMapper;
import com.petcare.user.model.entity.SysUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 模块 D 集成测试：库存原子扣减、出入库流水、账单生单/支付/作废、营收报表与跨模块回调。
 */
@SpringJUnitWebConfig(classes = {SpringConfig.class, SpringMvcConfig.class, ModuleDIntegrationTest.StubConfig.class})
class ModuleDIntegrationTest {

    private static final List<Long> COMPLETED_BOARDING_ORDERS = new CopyOnWriteArrayList<>();

    @Configuration
    static class StubConfig {
        /**
         * 模拟成员 C 的实现：方法名与 DESIGN 5 的回调契约一致，
         * 用于验证模块 D 支付寄养账单后会触发订单完成回调。
         */
        @Bean
        BoardingCallbackStub boardingCallbackStub() {
            return new BoardingCallbackStub();
        }
    }

    public static class BoardingCallbackStub {
        public void markOrderCompleted(Long boardingOrderId) {
            COMPLETED_BOARDING_ORDERS.add(boardingOrderId);
        }
    }

    @Autowired
    private WebApplicationContext wac;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private InventoryFacadeService inventoryFacadeService;

    @Autowired
    private BillFacadeService billFacadeService;

    @Autowired
    private BillService billService;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private Long adminId;
    private Long doctorId;
    private Long owner1Id;
    private Long owner2Id;
    private String adminToken;
    private String staffToken;
    private String doctorToken;
    private String owner1Token;
    private String owner2Token;

    @BeforeEach
    void setUp() throws Exception {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(wac).build();
        COMPLETED_BOARDING_ORDERS.clear();
        try (Connection conn = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(conn, new ClassPathResource("sql/schema-h2.sql"));
            ScriptUtils.executeSqlScript(conn, new ClassPathResource("sql/schema-h2-finance.sql"));
        }

        adminId = insertUser(RoleCode.ROLE_ID_ADMIN, "admin", "系统管理员", "13800000001");
        Long staffId = insertUser(RoleCode.ROLE_ID_STAFF, "staff1", "王前台", "13800000002");
        doctorId = insertUser(RoleCode.ROLE_ID_DOCTOR, "doctor1", "陈医生", "13800000003");
        owner1Id = insertUser(RoleCode.ROLE_ID_OWNER, "owner1", "张宠主", "13800000004");
        owner2Id = insertUser(RoleCode.ROLE_ID_OWNER, "owner2", "李宠主", "13800000005");

        adminToken = JwtUtil.generateToken(adminId, "admin", RoleCode.ADMIN);
        staffToken = JwtUtil.generateToken(staffId, "staff1", RoleCode.STAFF);
        doctorToken = JwtUtil.generateToken(doctorId, "doctor1", RoleCode.DOCTOR);
        owner1Token = JwtUtil.generateToken(owner1Id, "owner1", RoleCode.OWNER);
        owner2Token = JwtUtil.generateToken(owner2Id, "owner2", RoleCode.OWNER);
    }

    @Test
    void inventoryCreateStockInAdjustLowStockAndRbac() throws Exception {
        Map<String, Object> itemBody = new LinkedHashMap<>();
        itemBody.put("skuCode", "MED-AMOX-001");
        itemBody.put("itemName", "阿莫西林克拉维酸钾片");
        itemBody.put("category", 1);
        itemBody.put("spec", "250mg*12片/盒");
        itemBody.put("unit", "盒");
        itemBody.put("unitPrice", new BigDecimal("45.00"));
        itemBody.put("warningThreshold", 5);
        itemBody.put("status", 1);

        JsonNode created = postJson("/api/inventory", itemBody, staffToken);
        assertEquals(BizCode.SUCCESS, created.get("code").asInt());
        long itemId = created.at("/data/itemId").asLong();
        assertEquals(0, created.at("/data/stockQty").asInt());

        // SKU 唯一性 50001
        assertEquals(BizCode.SKU_ALREADY_EXISTS,
                postJson("/api/inventory", itemBody, staffToken).get("code").asInt());

        // 宠主无权维护库存 10003
        assertEquals(BizCode.FORBIDDEN,
                postJson("/api/inventory", itemBody, owner1Token).get("code").asInt());

        // 采购入库 20
        JsonNode stocked = postJson("/api/inventory/" + itemId + "/stock-in",
                Map.of("changeType", 1, "quantity", 20, "remark", "首采入库"), staffToken);
        assertEquals(BizCode.SUCCESS, stocked.get("code").asInt());
        assertEquals(20, stocked.at("/data/stockQty").asInt());

        // 盘亏报损 5
        JsonNode adjusted = postJson("/api/inventory/" + itemId + "/stock-adjust",
                Map.of("changeType", 4, "quantity", 5, "remark", "过期报损"), staffToken);
        assertEquals(BizCode.SUCCESS, adjusted.get("code").asInt());
        assertEquals(15, adjusted.at("/data/stockQty").asInt());

        // 调减超过余量 50002
        assertEquals(BizCode.STOCK_INSUFFICIENT, postJson("/api/inventory/" + itemId + "/stock-adjust",
                Map.of("changeType", 4, "quantity", 100), staffToken).get("code").asInt());

        // 入库接口只接受 1/3，传处方出库(2) 应参数错误
        assertEquals(BizCode.PARAM_ERROR, postJson("/api/inventory/" + itemId + "/stock-in",
                Map.of("changeType", 2, "quantity", 1), staffToken).get("code").asInt());

        // 预警阈值调到 20（只提交需要变更的字段），当前 15 触发低库存
        JsonNode updated = putJson("/api/inventory/" + itemId,
                Map.of("warningThreshold", 20, "unitPrice", new BigDecimal("50.00")), staffToken);
        assertEquals(BizCode.SUCCESS, updated.get("code").asInt());
        assertEquals(20, updated.at("/data/warningThreshold").asInt());
        assertEquals(0, new BigDecimal("50.00").compareTo(decimal(updated.at("/data/unitPrice"))));
        assertEquals("阿莫西林克拉维酸钾片", updated.at("/data/itemName").asText());

        JsonNode lowStockPage = getJson("/api/inventory?lowStockOnly=true", staffToken);
        assertEquals(1, lowStockPage.at("/data/total").asInt());

        JsonNode searched = getJson("/api/inventory?category=1&keyword=MED-AMOX", doctorToken);
        assertEquals(1, searched.at("/data/total").asInt());

        // 流水两条：最新为 -5（前 20 后 15），其次 +20
        JsonNode logs = getJson("/api/stock-logs?itemId=" + itemId, staffToken);
        assertEquals(2, logs.at("/data/total").asInt());
        assertEquals(-5, logs.at("/data/list/0/changeQty").asInt());
        assertEquals(20, logs.at("/data/list/0/beforeQty").asInt());
        assertEquals(15, logs.at("/data/list/0/afterQty").asInt());
        assertEquals("过期报损", logs.at("/data/list/0/remark").asText());
        assertEquals("王前台", logs.at("/data/list/0/operatorName").asText());
        assertEquals(20, logs.at("/data/list/1/changeQty").asInt());
        assertEquals("阿莫西林克拉维酸钾片", logs.at("/data/list/0/itemName").asText());

        // 宠主无权查库存与流水
        assertEquals(BizCode.FORBIDDEN, getJson("/api/inventory", owner1Token).get("code").asInt());
        assertEquals(BizCode.FORBIDDEN, getJson("/api/stock-logs", owner1Token).get("code").asInt());
    }

    @Test
    void prescriptionDeductionIsAtomicAndWritesEmrLog() throws Exception {
        long itemId = createItem("MED-RABIES-001", "狂犬疫苗", "60.00", 5);
        postJson("/api/inventory/" + itemId + "/stock-in",
                Map.of("changeType", 1, "quantity", 10), staffToken);

        ItemSnapshotDTO snapshot = inventoryFacadeService.deductStockForPrescription(itemId, 3, 9001L, doctorId);
        assertEquals(itemId, snapshot.getItemId());
        assertEquals("狂犬疫苗", snapshot.getItemName());
        assertEquals(0, new BigDecimal("60.00").compareTo(snapshot.getUnitPrice()));
        assertEquals(7, snapshot.getStockQtyAfter());

        JsonNode logs = getJson("/api/stock-logs?itemId=" + itemId + "&changeType=2", staffToken);
        assertEquals(1, logs.at("/data/total").asInt());
        assertEquals(-3, logs.at("/data/list/0/changeQty").asInt());
        assertEquals(10, logs.at("/data/list/0/beforeQty").asInt());
        assertEquals(7, logs.at("/data/list/0/afterQty").asInt());
        assertEquals("EMR", logs.at("/data/list/0/refBizType").asText());
        assertEquals(9001, logs.at("/data/list/0/refBizId").asLong());

        // 库存不足：条件更新影响 0 行 -> 50002，且不产生脏流水
        BizException insufficient = assertThrows(BizException.class,
                () -> inventoryFacadeService.deductStockForPrescription(itemId, 100, 9002L, doctorId));
        assertEquals(BizCode.STOCK_INSUFFICIENT, insufficient.getCode());
        assertEquals(1, getJson("/api/stock-logs?itemId=" + itemId + "&changeType=2", staffToken)
                .at("/data/total").asInt());

        // 下架药品不可开处方 -> 50003（只提交 status 的部分更新）
        assertEquals(BizCode.SUCCESS, putJson("/api/inventory/" + itemId,
                Map.of("status", 0), staffToken).get("code").asInt());

        BizException offShelf = assertThrows(BizException.class,
                () -> inventoryFacadeService.deductStockForPrescription(itemId, 1, 9003L, doctorId));
        assertEquals(BizCode.ITEM_OFF_SHELF, offShelf.getCode());

        BizException invalidQty = assertThrows(BizException.class,
                () -> inventoryFacadeService.deductStockForPrescription(itemId, 0, 9004L, doctorId));
        assertEquals(BizCode.PARAM_ERROR, invalidQty.getCode());
    }

    @Test
    void billLifecyclePayCallbackVoidAndRevenueReport() throws Exception {
        long itemId = createItem("MED-AMOX-002", "阿莫西林胶囊", "25.50", 5);
        postJson("/api/inventory/" + itemId + "/stock-in",
                Map.of("changeType", 1, "quantity", 20), staffToken);
        ItemSnapshotDTO snapshot = inventoryFacadeService.deductStockForPrescription(itemId, 2, 1001L, doctorId);

        // 模块 B 视角：诊疗费 + 2 盒药
        BillCreateRequest clinicBill = new BillCreateRequest();
        clinicBill.setOwnerId(owner1Id);
        clinicBill.setBizType(1);
        clinicBill.setBizId(1001L);
        clinicBill.setItems(List.of(
                new BillItemDTO(null, "门诊诊疗费", new BigDecimal("30.00"), 1),
                new BillItemDTO(itemId, snapshot.getItemName(), snapshot.getUnitPrice(), 2)));
        BillCreateResultDTO created = billFacadeService.createBill(clinicBill);
        assertNotNull(created.getBillId());
        assertTrue(created.getBillNo().startsWith("BL"));
        assertEquals(0, new BigDecimal("81.00").compareTo(created.getTotalAmount()));

        // 同一业务单据重复生单 -> 50005
        BizException duplicate = assertThrows(BizException.class, () -> billFacadeService.createBill(clinicBill));
        assertEquals(BizCode.BILL_ALREADY_EXISTS, duplicate.getCode());

        // Service 层直接调用：收银操作人不可为空 -> 10001
        BizException noOperator = assertThrows(BizException.class,
                () -> billService.payBill(created.getBillId(), 1, null, RoleCode.STAFF));
        assertEquals(BizCode.PARAM_ERROR, noOperator.getCode());

        // 宠主数据隔离
        JsonNode ownerBills = getJson("/api/bills", owner1Token);
        assertEquals(1, ownerBills.at("/data/total").asInt());
        assertEquals(created.getBillNo(), ownerBills.at("/data/list/0/billNo").asText());
        assertEquals("张宠主", ownerBills.at("/data/list/0/ownerName").asText());
        assertEquals(0, getJson("/api/bills", owner2Token).at("/data/total").asInt());

        // 详情 resultMap collection 级联两条明细
        JsonNode detail = getJson("/api/bills/" + created.getBillId(), owner1Token);
        assertEquals(BizCode.SUCCESS, detail.get("code").asInt());
        assertEquals(2, detail.at("/data/details").size());
        assertEquals("门诊诊疗费", detail.at("/data/details/0/feeName").asText());
        assertEquals(0, new BigDecimal("30.00")
                .compareTo(decimal(detail.at("/data/details/0/subtotalAmount"))));
        assertEquals(0, new BigDecimal("81.00").compareTo(decimal(detail.at("/data/totalAmount"))));
        assertEquals(BizCode.FORBIDDEN,
                getJson("/api/bills/" + created.getBillId(), owner2Token).get("code").asInt());

        // 支付核销 + 重复支付 50004
        JsonNode paid = postJson("/api/bills/" + created.getBillId() + "/pay",
                Map.of("payMethod", 3), owner1Token);
        assertEquals(BizCode.SUCCESS, paid.get("code").asInt());
        assertEquals(1, paid.at("/data/payStatus").asInt());
        assertEquals(3, paid.at("/data/payMethod").asInt());
        assertFalse(paid.at("/data/paidAt").isNull());
        assertEquals(BizCode.BILL_STATUS_INVALID, postJson("/api/bills/" + created.getBillId() + "/pay",
                Map.of("payMethod", 1), owner1Token).get("code").asInt());

        // 按状态/来源筛选，并校验列表中的收银员姓名
        JsonNode paidBills = getJson("/api/bills?payStatus=1&bizType=1", staffToken);
        assertEquals(1, paidBills.at("/data/total").asInt());
        assertEquals("张宠主", paidBills.at("/data/list/0/operatorName").asText());
        assertEquals(0, getJson("/api/bills?payStatus=0", staffToken).at("/data/total").asInt());

        // 报表：门诊营收 81、趋势补齐 7 天、用药 Top10、低库存 0
        JsonNode report = getJson("/api/reports/overview?days=7", adminToken);
        assertEquals(BizCode.SUCCESS, report.get("code").asInt());
        assertEquals(0, new BigDecimal("81.00").compareTo(decimal(report.at("/data/clinicRevenue"))));
        assertEquals(0, BigDecimal.ZERO.compareTo(decimal(report.at("/data/boardingRevenue"))));
        assertEquals(0, new BigDecimal("81.00").compareTo(decimal(report.at("/data/totalRevenue"))));
        assertEquals(7, report.at("/data/revenueTrend").size());
        assertEquals(0, new BigDecimal("81.00").compareTo(decimal(report.at("/data/revenueTrend/6/amount"))));
        assertEquals(1, report.at("/data/topMedicines").size());
        assertEquals(itemId, report.at("/data/topMedicines/0/itemId").asLong());
        assertEquals(2, report.at("/data/topMedicines/0/totalQty").asInt());
        assertEquals("阿莫西林胶囊", report.at("/data/topMedicines/0/itemName").asText());
        assertEquals(BizCode.FORBIDDEN, getJson("/api/reports/overview", staffToken).get("code").asInt());

        // 寄养账单支付成功 -> 回调模块 C 将订单置为完成
        BillCreateRequest boardingBill = new BillCreateRequest();
        boardingBill.setOwnerId(owner1Id);
        boardingBill.setBizType(2);
        boardingBill.setBizId(2002L);
        boardingBill.setItems(List.of(
                new BillItemDTO(null, "宠物寄养费（CAT-A01）", new BigDecimal("100.00"), 3)));
        BillCreateResultDTO boarding = billFacadeService.createBill(boardingBill);
        assertEquals(0, new BigDecimal("300.00").compareTo(boarding.getTotalAmount()));

        JsonNode boardingPaid = postJson("/api/bills/" + boarding.getBillId() + "/pay",
                Map.of("payMethod", 1), owner1Token);
        assertEquals(BizCode.SUCCESS, boardingPaid.get("code").asInt());
        assertEquals(1, boardingPaid.at("/data/payStatus").asInt());
        assertEquals(List.of(2002L), new ArrayList<>(COMPLETED_BOARDING_ORDERS));

        // 作废未支付账单 -> pay_status=2，作废后不可支付
        BillCreateRequest voidable = new BillCreateRequest();
        voidable.setOwnerId(owner1Id);
        voidable.setBizType(1);
        voidable.setBizId(1003L);
        voidable.setItems(List.of(new BillItemDTO(null, "复诊挂号费", new BigDecimal("50.00"), 1)));
        BillCreateResultDTO toVoid = billFacadeService.createBill(voidable);

        JsonNode voided = putJson("/api/bills/" + toVoid.getBillId() + "/void", Map.of(), adminToken);
        assertEquals(BizCode.SUCCESS, voided.get("code").asInt());
        assertEquals(2, getJson("/api/bills/" + toVoid.getBillId(), adminToken)
                .at("/data/payStatus").asInt());
        assertEquals(BizCode.BILL_STATUS_INVALID, postJson("/api/bills/" + toVoid.getBillId() + "/pay",
                Map.of("payMethod", 1), owner1Token).get("code").asInt());
        // 非管理员不能作废
        assertEquals(BizCode.FORBIDDEN, putJson("/api/bills/" + toVoid.getBillId() + "/void",
                Map.of(), staffToken).get("code").asInt());

        // 最终报表：门诊 81 + 寄养 300 = 381（作废单不计入）
        JsonNode finalReport = getJson("/api/reports/overview?days=7", adminToken);
        assertEquals(0, new BigDecimal("81.00").compareTo(decimal(finalReport.at("/data/clinicRevenue"))));
        assertEquals(0, new BigDecimal("300.00").compareTo(decimal(finalReport.at("/data/boardingRevenue"))));
        assertEquals(0, new BigDecimal("381.00").compareTo(decimal(finalReport.at("/data/totalRevenue"))));
        assertEquals(0, new BigDecimal("381.00")
                .compareTo(decimal(finalReport.at("/data/revenueTrend/6/amount"))));
    }

    @Test
    void topMedicinesGroupByItemIdAcrossRenameAndDuplicateName() throws Exception {
        long itemA = createItem("MED-DUP-001", "同名药品", "10.00", 5);
        long itemB = createItem("MED-DUP-002", "同名药品", "20.00", 5);
        postJson("/api/inventory/" + itemA + "/stock-in", Map.of("changeType", 1, "quantity", 10), staffToken);
        postJson("/api/inventory/" + itemB + "/stock-in", Map.of("changeType", 1, "quantity", 10), staffToken);

        // 第一次：A 开 2 盒并支付
        ItemSnapshotDTO snapA1 = inventoryFacadeService.deductStockForPrescription(itemA, 2, 7001L, doctorId);
        BillCreateResultDTO bill1 = billFacadeService.createBill(
                drugBill(7001L, itemA, snapA1.getItemName(), snapA1.getUnitPrice(), 2));
        payBillAndAssert(bill1);

        // A 改名后，再次开 1 盒并支付
        assertEquals(BizCode.SUCCESS, putJson("/api/inventory/" + itemA,
                Map.of("itemName", "改名后药品"), staffToken).get("code").asInt());
        ItemSnapshotDTO snapA2 = inventoryFacadeService.deductStockForPrescription(itemA, 1, 7002L, doctorId);
        BillCreateResultDTO bill2 = billFacadeService.createBill(
                drugBill(7002L, itemA, snapA2.getItemName(), snapA2.getUnitPrice(), 1));
        payBillAndAssert(bill2);

        // B 与 A 改名前的快照同名，开 1 盒并支付
        ItemSnapshotDTO snapB = inventoryFacadeService.deductStockForPrescription(itemB, 1, 7003L, doctorId);
        BillCreateResultDTO bill3 = billFacadeService.createBill(
                drugBill(7003L, itemB, snapB.getItemName(), snapB.getUnitPrice(), 1));
        payBillAndAssert(bill3);

        // 按 item_id 归并：A 改名前后合计 3，B 独立 1；展示当前品名
        JsonNode top = getJson("/api/reports/overview?days=7", adminToken).at("/data/topMedicines");
        assertEquals(2, top.size());
        assertEquals(itemA, top.at("/0/itemId").asLong());
        assertEquals("改名后药品", top.at("/0/itemName").asText());
        assertEquals(3, top.at("/0/totalQty").asInt());
        assertEquals(itemB, top.at("/1/itemId").asLong());
        assertEquals("同名药品", top.at("/1/itemName").asText());
        assertEquals(1, top.at("/1/totalQty").asInt());
    }

    private BillCreateRequest drugBill(Long bizId, long itemId, String feeName, BigDecimal unitPrice, int quantity) {
        BillCreateRequest request = new BillCreateRequest();
        request.setOwnerId(owner1Id);
        request.setBizType(1);
        request.setBizId(bizId);
        request.setItems(List.of(new BillItemDTO(itemId, feeName, unitPrice, quantity)));
        return request;
    }

    private void payBillAndAssert(BillCreateResultDTO bill) throws Exception {
        JsonNode res = postJson("/api/bills/" + bill.getBillId() + "/pay", Map.of("payMethod", 1), owner1Token);
        assertEquals(BizCode.SUCCESS, res.get("code").asInt());
    }

    private long createItem(String skuCode, String itemName, String unitPrice, int threshold) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("skuCode", skuCode);
        body.put("itemName", itemName);
        body.put("category", 1);
        body.put("spec", "10ml*10支/盒");
        body.put("unit", "盒");
        body.put("unitPrice", new BigDecimal(unitPrice));
        body.put("warningThreshold", threshold);
        body.put("status", 1);
        JsonNode res = postJson("/api/inventory", body, staffToken);
        assertEquals(BizCode.SUCCESS, res.get("code").asInt());
        return res.at("/data/itemId").asLong();
    }

    private Long insertUser(long roleId, String username, String realName, String phone) {
        SysUser user = new SysUser();
        user.setRoleId(roleId);
        user.setUsername(username);
        user.setPasswordHash("$2a$10$0123456789012345678901234567890123456789012345678901");
        user.setRealName(realName);
        user.setPhone(phone);
        user.setAvatarUrl("");
        user.setSpecialty("");
        user.setStatus(1);
        sysUserMapper.insert(user);
        return user.getUserId();
    }

    private JsonNode postJson(String url, Object body, String token) throws Exception {
        var req = post(url).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
        if (token != null) {
            req.header("Authorization", "Bearer " + token);
        }
        MvcResult res = mockMvc.perform(req).andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    private JsonNode putJson(String url, Object body, String token) throws Exception {
        var req = put(url).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
        if (token != null) {
            req.header("Authorization", "Bearer " + token);
        }
        MvcResult res = mockMvc.perform(req).andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    private JsonNode getJson(String url, String token) throws Exception {
        var req = get(url);
        if (token != null) {
            req.header("Authorization", "Bearer " + token);
        }
        MvcResult res = mockMvc.perform(req).andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    private BigDecimal decimal(JsonNode node) {
        return new BigDecimal(node.asText());
    }
}
