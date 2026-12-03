package com.petcare.user;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.common.constant.BizCode;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.exception.BizException;
import com.petcare.common.util.JwtUtil;
import com.petcare.common.util.PasswordUtil;
import com.petcare.common.util.TokenBlacklist;
import com.petcare.config.SpringConfig;
import com.petcare.config.SpringMvcConfig;
import com.petcare.user.mapper.SysUserMapper;
import com.petcare.user.model.entity.SysUser;
import com.petcare.user.model.vo.PetSimpleVO;
import com.petcare.user.model.vo.UserSimpleVO;
import com.petcare.user.service.UserFacadeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitWebConfig(classes = {SpringConfig.class, SpringMvcConfig.class})
class ModuleAIntegrationTest {

    @Autowired
    private WebApplicationContext wac;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private UserFacadeService userFacadeService;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private String adminToken;
    private Long adminId;

    @BeforeEach
    void setUp() throws Exception {
        TokenBlacklist.clear();
        this.mockMvc = MockMvcBuilders.webAppContextSetup(wac).build();
        try (Connection conn = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(conn, new ClassPathResource("sql/schema-h2.sql"));
        }

        SysUser admin = new SysUser();
        admin.setRoleId(RoleCode.ROLE_ID_ADMIN);
        admin.setUsername("admin");
        admin.setPasswordHash(PasswordUtil.hash("admin123"));
        admin.setRealName("系统管理员");
        admin.setPhone("13800000001");
        admin.setAvatarUrl("");
        admin.setSpecialty("");
        admin.setStatus(1);
        sysUserMapper.insert(admin);
        this.adminId = admin.getUserId();
        this.adminToken = JwtUtil.generateToken(admin.getUserId(), admin.getUsername(), RoleCode.ADMIN);
    }

    @Test
    void authRegisterLoginMeAndDisabledCheck() throws Exception {
        // 1. Register owner
        String regBody = objectMapper.writeValueAsString(Map.of(
                "username", "owner1",
                "password", "123456",
                "realName", "张宠主",
                "phone", "13900000001"
        ));
        JsonNode regRes = postJson("/api/auth/register", regBody, null);
        assertEquals(BizCode.SUCCESS, regRes.get("code").asInt());
        assertEquals(RoleCode.OWNER, regRes.at("/data/roleCode").asText());
        long ownerId = regRes.at("/data/userId").asLong();

        // 2. Duplicate register -> 20003
        JsonNode dupRes = postJson("/api/auth/register", regBody, null);
        assertEquals(BizCode.USER_ALREADY_EXISTS, dupRes.get("code").asInt());

        // 3. Wrong password -> 20001
        String badLogin = objectMapper.writeValueAsString(Map.of("username", "owner1", "password", "wrong"));
        JsonNode badRes = postJson("/api/auth/login", badLogin, null);
        assertEquals(BizCode.LOGIN_FAILED, badRes.get("code").asInt());

        // 4. Valid login
        String loginBody = objectMapper.writeValueAsString(Map.of("username", "owner1", "password", "123456"));
        JsonNode loginRes = postJson("/api/auth/login", loginBody, null);
        assertEquals(BizCode.SUCCESS, loginRes.get("code").asInt());
        String token = loginRes.at("/data/token").asText();
        assertFalse(token.isEmpty());

        // 5. /api/auth/me without token -> 10002
        JsonNode noAuthMe = getJson("/api/auth/me", null);
        assertEquals(BizCode.UNAUTHORIZED, noAuthMe.get("code").asInt());

        // 6. /api/auth/me with token -> 200
        JsonNode meRes = getJson("/api/auth/me", token);
        assertEquals(BizCode.SUCCESS, meRes.get("code").asInt());
        assertEquals("owner1", meRes.at("/data/username").asText());

        // 7. Admin disables owner -> login returns 20002
        String disableBody = objectMapper.writeValueAsString(Map.of("status", 0));
        JsonNode statusRes = putJson("/api/users/" + ownerId + "/status", disableBody, adminToken);
        assertEquals(BizCode.SUCCESS, statusRes.get("code").asInt());

        JsonNode disabledLogin = postJson("/api/auth/login", loginBody, null);
        assertEquals(BizCode.USER_DISABLED, disabledLogin.get("code").asInt());
    }

    @Test
    void staffCreationRbacAndDoctorsList() throws Exception {
        // Register an owner
        String ownerToken = registerAndLogin("owner_a", "13900000010", "李四");

        // Owner cannot create staff -> 10003
        String staffBody = objectMapper.writeValueAsString(Map.of(
                "username", "dr_wang",
                "password", "123456",
                "realName", "王医生",
                "phone", "13700000001",
                "roleId", 2,
                "specialty", "猫科主治"
        ));
        JsonNode forbiddenRes = postJson("/api/users/staff", staffBody, ownerToken);
        assertEquals(BizCode.FORBIDDEN, forbiddenRes.get("code").asInt());

        // Admin creates doctor
        JsonNode docRes = postJson("/api/users/staff", staffBody, adminToken);
        assertEquals(BizCode.SUCCESS, docRes.get("code").asInt());
        assertEquals(RoleCode.DOCTOR, docRes.at("/data/roleCode").asText());
        long doctorId = docRes.at("/data/userId").asLong();

        // Any authenticated user can list active doctors
        JsonNode doctorsRes = getJson("/api/users/doctors", ownerToken);
        assertEquals(BizCode.SUCCESS, doctorsRes.get("code").asInt());
        assertEquals(1, doctorsRes.get("data").size());
        assertEquals("王医生", doctorsRes.at("/data/0/realName").asText());

        // Admin lists users filtered by roleCode
        JsonNode usersPage = getJson("/api/users?roleCode=DOCTOR&pageNum=1&pageSize=10", adminToken);
        assertEquals(BizCode.SUCCESS, usersPage.get("code").asInt());
        assertEquals(1, usersPage.at("/data/total").asInt());

        // Facade verifyActiveDoctor
        assertDoesNotThrow(() -> userFacadeService.verifyActiveDoctor(doctorId));
        assertThrows(BizException.class, () -> userFacadeService.verifyActiveDoctor(adminId));
    }

    @Test
    void petCrudOwnershipAndVaccineAlerts() throws Exception {
        String owner1Token = registerAndLogin("pet_owner1", "13900000101", "宠主一");
        String owner2Token = registerAndLogin("pet_owner2", "13900000102", "宠主二");

        // Create doctor
        String docBody = objectMapper.writeValueAsString(Map.of(
                "username", "dr_chen",
                "password", "123456",
                "realName", "陈医生",
                "phone", "13700000002",
                "roleId", 2,
                "specialty", "外科"
        ));
        postJson("/api/users/staff", docBody, adminToken);
        String docToken = login("dr_chen", "123456");

        // Owner1 creates pet
        String petBody = objectMapper.writeValueAsString(Map.of(
                "petName", "布丁",
                "species", "猫",
                "breed", "布偶猫",
                "gender", 2,
                "weightKg", 4.25,
                "isNeutered", 1,
                "allergyNote", "无"
        ));
        JsonNode createPetRes = postJson("/api/pets", petBody, owner1Token);
        assertEquals(BizCode.SUCCESS, createPetRes.get("code").asInt());
        long petId = createPetRes.at("/data/petId").asLong();
        long owner1Id = createPetRes.at("/data/ownerId").asLong();

        // Owner2 cannot update or delete Owner1's pet -> 20004
        JsonNode hijackUpdate = putJson("/api/pets/" + petId, petBody, owner2Token);
        assertEquals(BizCode.PET_NOT_OWNED, hijackUpdate.get("code").asInt());

        JsonNode hijackDelete = deleteJson("/api/pets/" + petId, owner2Token);
        assertEquals(BizCode.PET_NOT_OWNED, hijackDelete.get("code").asInt());

        // UserFacadeService.verifyPetOwnership
        PetSimpleVO verified = userFacadeService.verifyPetOwnership(petId, owner1Id);
        assertEquals("布丁", verified.getPetName());
        BizException ex = assertThrows(BizException.class, () -> userFacadeService.verifyPetOwnership(petId, 99999L));
        assertEquals(BizCode.PET_NOT_OWNED, ex.getCode());

        // Owner cannot create vaccine -> 10003
        String vacBody = objectMapper.writeValueAsString(Map.of(
                "petId", petId,
                "vaccineName", "猫三联",
                "vaccineType", 1,
                "vaccinatedDate", LocalDate.now().minusMonths(11).toString(),
                "nextDueDate", LocalDate.now().plusDays(10).toString(),
                "batchNo", "B202601"
        ));
        JsonNode ownerVacRes = postJson("/api/vaccines", vacBody, owner1Token);
        assertEquals(BizCode.FORBIDDEN, ownerVacRes.get("code").asInt());

        // Doctor creates vaccine
        JsonNode docVacRes = postJson("/api/vaccines", vacBody, docToken);
        assertEquals(BizCode.SUCCESS, docVacRes.get("code").asInt());
        assertEquals("猫三联", docVacRes.at("/data/vaccineName").asText());

        // Owner1 sees vaccine alert (due in 10 days <= 30 days)
        JsonNode alertRes = getJson("/api/vaccines/alerts", owner1Token);
        assertEquals(BizCode.SUCCESS, alertRes.get("code").asInt());
        assertEquals(1, alertRes.at("/data/total").asInt());
        assertFalse(alertRes.at("/data/list/0/expired").asBoolean());

        // Owner2 sees 0 alerts
        JsonNode owner2Alerts = getJson("/api/vaccines/alerts", owner2Token);
        assertEquals(0, owner2Alerts.at("/data/total").asInt());

        // Owner1 deletes pet -> listPets returns 0
        JsonNode delRes = deleteJson("/api/pets/" + petId, owner1Token);
        assertEquals(BizCode.SUCCESS, delRes.get("code").asInt());
        JsonNode listAfterDel = getJson("/api/pets", owner1Token);
        assertEquals(0, listAfterDel.at("/data/total").asInt());

        // Facade getUserSimpleById should not expose password
        UserSimpleVO vo = userFacadeService.getUserSimpleById(owner1Id);
        assertNotNull(vo);
        assertEquals("pet_owner1", vo.getUsername());
    }

    @Test
    void logoutRoleAssignmentAopAndAuditLogQuery() throws Exception {
        // 1. Register and login owner, then logout -> old token becomes invalid
        String ownerToken = registerAndLogin("logout_user", "13900000201", "退出测试用户");
        JsonNode meBefore = getJson("/api/auth/me", ownerToken);
        assertEquals(BizCode.SUCCESS, meBefore.get("code").asInt());
        long userId = meBefore.at("/data/userId").asLong();

        JsonNode logoutRes = postJson("/api/auth/logout", "{}", ownerToken);
        assertEquals(BizCode.SUCCESS, logoutRes.get("code").asInt());

        JsonNode meAfter = getJson("/api/auth/me", ownerToken);
        assertEquals(BizCode.UNAUTHORIZED, meAfter.get("code").asInt());

        // 2. Non-admin cannot list roles, assign roles, or query audit logs (AOP @RequireRole -> 10003)
        String freshOwnerToken = login("logout_user", "123456");
        assertEquals(BizCode.FORBIDDEN, getJson("/api/users/roles", freshOwnerToken).get("code").asInt());
        assertEquals(BizCode.FORBIDDEN, getJson("/api/audit-logs", freshOwnerToken).get("code").asInt());
        String roleBody = objectMapper.writeValueAsString(Map.of("roleId", 2, "specialty", "骨科"));
        assertEquals(BizCode.FORBIDDEN, putJson("/api/users/" + userId + "/role", roleBody, freshOwnerToken).get("code").asInt());

        // 3. Admin lists roles & promotes user to DOCTOR
        JsonNode rolesRes = getJson("/api/users/roles", adminToken);
        assertEquals(BizCode.SUCCESS, rolesRes.get("code").asInt());
        assertEquals(4, rolesRes.get("data").size());

        JsonNode promoteRes = putJson("/api/users/" + userId + "/role", roleBody, adminToken);
        assertEquals(BizCode.SUCCESS, promoteRes.get("code").asInt());
        assertEquals(RoleCode.DOCTOR, promoteRes.at("/data/roleCode").asText());
        assertEquals("骨科", promoteRes.at("/data/specialty").asText());

        // Admin cannot downgrade self
        String selfDowngrade = objectMapper.writeValueAsString(Map.of("roleId", 4));
        JsonNode selfRes = putJson("/api/users/" + adminId + "/role", selfDowngrade, adminToken);
        assertEquals(BizCode.PARAM_ERROR, selfRes.get("code").asInt());

        // 4. Admin queries persisted sys_audit_log records (includes SUCCESS & FAIL)
        JsonNode auditSuccess = getJson("/api/audit-logs?module=USER&status=SUCCESS&pageNum=1&pageSize=20", adminToken);
        assertEquals(BizCode.SUCCESS, auditSuccess.get("code").asInt());
        assertTrue(auditSuccess.at("/data/total").asInt() >= 3);

        JsonNode auditFail = getJson("/api/audit-logs?module=USER&status=FAIL&pageNum=1&pageSize=20", adminToken);
        assertEquals(BizCode.SUCCESS, auditFail.get("code").asInt());
        assertTrue(auditFail.at("/data/total").asInt() >= 1);
    }

    @Test
    void adminDashboardBatchOpsAndMultiSort() throws Exception {
        String owner1Token = registerAndLogin("batch_owner1", "13900000301", "批量宠主1");
        String owner2Token = registerAndLogin("batch_owner2", "13900000302", "批量宠主2");
        long owner1Id = getJson("/api/auth/me", owner1Token).at("/data/userId").asLong();
        long owner2Id = getJson("/api/auth/me", owner2Token).at("/data/userId").asLong();

        // Non-admin cannot access admin dashboard or batch ops -> 10003
        assertEquals(BizCode.FORBIDDEN, getJson("/api/admin/dashboard", owner1Token).get("code").asInt());

        // Create two pets with different species & weights
        long catId = postJson("/api/pets", objectMapper.writeValueAsString(Map.of(
                "petName", "团子", "species", "猫", "breed", "美短", "weightKg", 3.50
        )), owner1Token).at("/data/petId").asLong();
        long dogId = postJson("/api/pets", objectMapper.writeValueAsString(Map.of(
                "petName", "大黄", "species", "狗", "breed", "金毛", "weightKg", 25.00
        )), owner2Token).at("/data/petId").asLong();

        // Multi-sort & species filter on pets
        JsonNode sortedPets = getJson("/api/pets?sortBy=weight_kg&sortOrder=desc&pageNum=1&pageSize=10", adminToken);
        assertEquals(BizCode.SUCCESS, sortedPets.get("code").asInt());
        assertEquals("大黄", sortedPets.at("/data/list/0/petName").asText());

        JsonNode catsOnly = getJson("/api/pets?species=猫&pageNum=1&pageSize=10", adminToken);
        assertEquals(1, catsOnly.at("/data/total").asInt());

        // Admin dashboard overview
        JsonNode dash = getJson("/api/admin/dashboard", adminToken);
        assertEquals(BizCode.SUCCESS, dash.get("code").asInt());
        assertEquals(3, dash.at("/data/totalUsers").asInt());
        assertEquals(2, dash.at("/data/totalPets").asInt());
        assertEquals(1, dash.at("/data/speciesCounts/猫").asInt());
        assertEquals(1, dash.at("/data/speciesCounts/狗").asInt());

        // Batch disable users: self-disable guard -> 10001
        String selfBatch = objectMapper.writeValueAsString(Map.of("userIds", java.util.List.of(adminId, owner1Id), "status", 0));
        assertEquals(BizCode.PARAM_ERROR, putJson("/api/users/batch-status", selfBatch, adminToken).get("code").asInt());

        // Batch disable owner1 & owner2 -> 200
        String validBatch = objectMapper.writeValueAsString(Map.of("userIds", java.util.List.of(owner1Id, owner2Id), "status", 0));
        JsonNode batchRes = putJson("/api/users/batch-status", validBatch, adminToken);
        assertEquals(BizCode.SUCCESS, batchRes.get("code").asInt());
        assertEquals(2, batchRes.get("data").asInt());

        // Batch logical delete pets via MP @TableLogic
        String delBatchBody = objectMapper.writeValueAsString(Map.of("petIds", java.util.List.of(catId, dogId)));
        var delReq = delete("/api/pets/batch")
                .contentType(MediaType.APPLICATION_JSON)
                .content(delBatchBody)
                .header("Authorization", "Bearer " + adminToken);
        JsonNode delBatchRes = objectMapper.readTree(
                mockMvc.perform(delReq).andExpect(status().isOk()).andReturn()
                        .getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertEquals(BizCode.SUCCESS, delBatchRes.get("code").asInt());
        assertEquals(2, delBatchRes.get("data").asInt());
        assertEquals(0, getJson("/api/pets", adminToken).at("/data/total").asInt());
    }

    private String registerAndLogin(String username, String phone, String realName) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "username", username,
                "password", "123456",
                "realName", realName,
                "phone", phone
        ));
        postJson("/api/auth/register", body, null);
        return login(username, "123456");
    }

    private String login(String username, String password) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("username", username, "password", password));
        JsonNode res = postJson("/api/auth/login", body, null);
        return res.at("/data/token").asText();
    }

    private JsonNode postJson(String url, String body, String token) throws Exception {
        var req = post(url).contentType(MediaType.APPLICATION_JSON).content(body);
        if (token != null) req.header("Authorization", "Bearer " + token);
        MvcResult res = mockMvc.perform(req).andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    private JsonNode putJson(String url, String body, String token) throws Exception {
        var req = put(url).contentType(MediaType.APPLICATION_JSON).content(body);
        if (token != null) req.header("Authorization", "Bearer " + token);
        MvcResult res = mockMvc.perform(req).andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    private JsonNode getJson(String url, String token) throws Exception {
        var req = get(url);
        if (token != null) req.header("Authorization", "Bearer " + token);
        MvcResult res = mockMvc.perform(req).andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    private JsonNode deleteJson(String url, String token) throws Exception {
        var req = delete(url);
        if (token != null) req.header("Authorization", "Bearer " + token);
        MvcResult res = mockMvc.perform(req).andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }
}
