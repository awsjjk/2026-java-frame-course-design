package com.petcare.boarding;

import com.petcare.boarding.model.dto.BoardingCheckOutDTO;
import com.petcare.boarding.model.dto.BoardingOrderCreateDTO;
import com.petcare.boarding.model.dto.CageSaveDTO;
import com.petcare.boarding.model.dto.CareLogCreateDTO;
import com.petcare.boarding.model.dto.ReviewCreateDTO;
import com.petcare.boarding.model.vo.BoardingOrderVO;
import com.petcare.boarding.model.vo.CageVO;
import com.petcare.boarding.model.vo.CareLogVO;
import com.petcare.boarding.model.vo.ReviewPageVO;
import com.petcare.boarding.model.vo.ReviewVO;
import com.petcare.boarding.service.BoardingOrderService;
import com.petcare.boarding.service.CageService;
import com.petcare.boarding.service.CareLogService;
import com.petcare.boarding.service.ReviewService;
import com.petcare.common.context.UserContext;
import com.petcare.common.exception.BizException;
import com.petcare.config.SpringConfig;
import com.petcare.config.SpringMvcConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 模块C（寄养照护）集成测试：覆盖笼位维护、撞笼检测、入住退房状态机、照护日志与评价。
 */
@SpringJUnitWebConfig(classes = {SpringConfig.class, SpringMvcConfig.class})
class ModuleCIntegrationTest {

    @Autowired
    private DataSource dataSource;
    @Autowired
    private CageService cageService;
    @Autowired
    private BoardingOrderService orderService;
    @Autowired
    private CareLogService careLogService;
    @Autowired
    private ReviewService reviewService;

    private JdbcTemplate jdbc;

    @BeforeEach
    void setUp() throws Exception {
        jdbc = new JdbcTemplate(dataSource);
        try (Connection connection = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(connection, new ClassPathResource("sql/schema-h2.sql"));
            ScriptUtils.executeSqlScript(connection, new ClassPathResource("boarding/schema-c.sql"));
            // 退房会调用模块D统一生单，需要账单相关表
            ScriptUtils.executeSqlScript(connection, new ClassPathResource("sql/schema-h2-finance.sql"));
        }
        for (int i = 1; i <= 6; i++) {
            int roleId = i == 1 ? 1 : (i == 2 || i == 5) ? 3 : i == 3 ? 2 : 4;
            jdbc.update("INSERT INTO sys_user(user_id,role_id,username,password_hash,real_name,phone) VALUES(?,?,?,?,?,?)",
                    i, roleId, "u" + i, "unused", "用户" + i, "1380000000" + i);
        }
        jdbc.update("INSERT INTO pet_profile(pet_id,owner_id,pet_name,species) VALUES(1,4,'猫咪','猫')");
        jdbc.update("INSERT INTO pet_profile(pet_id,owner_id,pet_name,species) VALUES(2,6,'狗狗','狗')");
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    private void login(long userId, String roleCode) {
        UserContext.set(new UserContext.LoginUser(userId, "u" + userId, roleCode));
    }

    private CageSaveDTO cageRequest(String code, String price) {
        CageSaveDTO dto = new CageSaveDTO();
        dto.setCageCode(code);
        dto.setRoomType(1);
        dto.setSuitableSpecies("猫");
        dto.setDailyPrice(new BigDecimal(price));
        dto.setDescription("标准间");
        return dto;
    }

    private BoardingOrderCreateDTO orderRequest(long cageId, long petId, LocalDate checkIn, LocalDate checkOut) {
        BoardingOrderCreateDTO dto = new BoardingOrderCreateDTO();
        dto.setCageId(cageId);
        dto.setPetId(petId);
        dto.setCheckInDate(checkIn);
        dto.setCheckOutDate(checkOut);
        dto.setSpecialNote("少吃多餐");
        return dto;
    }

    private long createCage(String code, String price) {
        login(2, "STAFF");
        return cageService.createCage(cageRequest(code, price)).getCageId();
    }

    private int cageStatus(long cageId) {
        Integer status = jdbc.queryForObject("SELECT status FROM boarding_cage WHERE cage_id = ?", Integer.class, cageId);
        return status == null ? -1 : status;
    }

    private int orderStatus(long orderId) {
        Integer status = jdbc.queryForObject("SELECT status FROM boarding_order WHERE order_id = ?", Integer.class, orderId);
        return status == null ? -1 : status;
    }

    @Test
    void cageCreateRejectsDuplicateCodeAndHandlesStatus() {
        long cageId = createCage("A-01", "88.00");

        assertEquals(1, cageStatus(cageId));
        BizException duplicated = assertThrows(BizException.class,
                () -> cageService.createCage(cageRequest("A-01", "99.00")));
        assertEquals(10005, duplicated.getCode());

        CageVO updated = cageService.updateStatus(cageId, statusRequest(0));
        assertEquals(0, updated.getStatus());

        BizException occupied = assertThrows(BizException.class,
                () -> cageService.updateStatus(cageId, statusRequest(2)));
        assertEquals(40003, occupied.getCode());
    }

    private com.petcare.boarding.model.dto.CageStatusDTO statusRequest(int status) {
        com.petcare.boarding.model.dto.CageStatusDTO dto = new com.petcare.boarding.model.dto.CageStatusDTO();
        dto.setStatus(status);
        return dto;
    }

    @Test
    void staffViewSeesDisabledCageOwnerDoesNot() {
        long cageId = createCage("A-08", "150.00");
        cageService.updateStatus(cageId, statusRequest(0));

        List<CageVO> staffView = cageService.listAvailable(LocalDate.now(), LocalDate.now().plusDays(1), null, true);
        assertEquals(1, staffView.size());
        assertEquals(0, staffView.get(0).getStatus());

        login(4, "OWNER");
        List<CageVO> ownerView = cageService.listAvailable(LocalDate.now(), LocalDate.now().plusDays(1), null, false);
        assertTrue(ownerView.isEmpty());
    }

    @Test
    void disinfectingCageStillBookableForFutureWindow() {
        long cageId = createCage("A-09", "150.00");
        login(2, "STAFF");
        cageService.updateStatus(cageId, statusRequest(3));

        login(4, "OWNER");
        LocalDate in = LocalDate.now().plusDays(5);
        BoardingOrderVO vo = orderService.createOrder(orderRequest(cageId, 1L, in, in.plusDays(2)));
        assertEquals(0, vo.getStatus());
    }

    @Test
    void repeatedCheckOutIsRejected() {
        long cageId = createCage("A-10", "90.00");
        login(4, "OWNER");
        LocalDate in = LocalDate.now();
        BoardingOrderVO order = orderService.createOrder(orderRequest(cageId, 1L, in, in.plusDays(2)));
        login(2, "STAFF");
        orderService.checkIn(order.getOrderId());

        com.petcare.boarding.model.dto.BoardingCheckOutDTO out = new com.petcare.boarding.model.dto.BoardingCheckOutDTO();
        out.setActualCheckoutDate(in);
        orderService.checkOut(order.getOrderId(), out);

        BizException again = assertThrows(BizException.class,
                () -> orderService.checkOut(order.getOrderId(), out));
        assertEquals(40003, again.getCode());
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM boarding_order WHERE actual_checkout_date IS NOT NULL", Integer.class));
    }

    @Test
    void careLogReturnsCaretakerNameAndCreatedAt() {
        long cageId = createCage("A-11", "90.00");
        login(4, "OWNER");
        LocalDate in = LocalDate.now();
        BoardingOrderVO order = orderService.createOrder(orderRequest(cageId, 1L, in, in.plusDays(2)));
        login(2, "STAFF");
        orderService.checkIn(order.getOrderId());

        CareLogVO vo = careLogService.createLog(order.getOrderId(), newCareLog(in));
        String expectedName = jdbc.queryForObject(
                "SELECT real_name FROM sys_user WHERE user_id = 2", String.class);
        assertEquals(expectedName, vo.getCaretakerName());
        assertNotNull(vo.getCreatedAt());
    }

    private CareLogCreateDTO newCareLog(LocalDate logDate) {
        CareLogCreateDTO dto = new CareLogCreateDTO();
        dto.setLogDate(logDate);
        dto.setAppetiteStatus(1);
        dto.setStoolStatus(1);
        dto.setActivityNote("精神良好");
        return dto;
    }

    @Test
    void availableQueryFiltersDateConflict() {
        long cageId = createCage("A-02", "100.00");
        login(4, "OWNER");
        LocalDate in = LocalDate.now().plusDays(2);
        orderService.createOrder(orderRequest(cageId, 1L, in, in.plusDays(2)));

        List<CageVO> today = cageService.listAvailable(LocalDate.now(), LocalDate.now().plusDays(1), null, false);
        assertEquals(1, today.size());

        List<CageVO> overlapped = cageService.listAvailable(in, in.plusDays(1), null, false);
        assertTrue(overlapped.isEmpty());

        List<CageVO> after = cageService.listAvailable(in.plusDays(2), in.plusDays(3), null, false);
        assertEquals(1, after.size());
    }

    @Test
    void duplicateBookingInSameWindowRejected() {
        long cageId = createCage("A-03", "120.00");
        login(4, "OWNER");
        LocalDate in = LocalDate.now().plusDays(1);
        orderService.createOrder(orderRequest(cageId, 1L, in, in.plusDays(3)));

        BizException conflict = assertThrows(BizException.class,
                () -> orderService.createOrder(orderRequest(cageId, 1L, in.plusDays(1), in.plusDays(2))));
        assertEquals(40002, conflict.getCode());
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM boarding_order", Integer.class));
    }

    @Test
    void invalidDateRangeRejected() {
        long cageId = createCage("A-04", "120.00");
        login(4, "OWNER");
        LocalDate today = LocalDate.now();
        BizException past = assertThrows(BizException.class,
                () -> orderService.createOrder(orderRequest(cageId, 1L, today.minusDays(1), today.plusDays(1))));
        assertEquals(40001, past.getCode());
        BizException reversed = assertThrows(BizException.class,
                () -> orderService.createOrder(orderRequest(cageId, 1L, today, today)));
        assertEquals(40001, reversed.getCode());
    }

    @Test
    void checkInAndCheckOutUpdateCageStatusAndAmount() {
        long cageId = createCage("B-01", "88.00");
        login(4, "OWNER");
        LocalDate in = LocalDate.now().plusDays(1);
        BoardingOrderVO created = orderService.createOrder(orderRequest(cageId, 1L, in, in.plusDays(3)));
        assertEquals(new BigDecimal("264.00"), created.getEstimatedAmount());

        login(2, "STAFF");
        BoardingOrderVO checkedIn = orderService.checkIn(created.getOrderId());
        assertEquals(1, checkedIn.getStatus());
        assertEquals(2, cageStatus(cageId));

        BizException repeated = assertThrows(BizException.class, () -> orderService.checkIn(created.getOrderId()));
        assertEquals(40003, repeated.getCode());

        BoardingCheckOutDTO checkout = new BoardingCheckOutDTO();
        checkout.setActualCheckoutDate(in.plusDays(2));
        BoardingOrderVO settled = orderService.checkOut(created.getOrderId(), checkout);
        assertEquals(2, settled.getStatus());
        assertEquals(new BigDecimal("176.00"), settled.getActualAmount());
        assertEquals(3, cageStatus(cageId));

        jdbc.update("UPDATE boarding_order SET status = 2 WHERE order_id = ?", created.getOrderId());
        orderService.markOrderCompleted(created.getOrderId());
        assertEquals(3, orderStatus(created.getOrderId()));
    }

    @Test
    void checkOutWithoutBodyFallsBackToTodayAndChargesAtLeastOneNight() {
        long cageId = createCage("B-02", "50.00");
        login(4, "OWNER");
        LocalDate today = LocalDate.now();
        BoardingOrderVO created = orderService.createOrder(orderRequest(cageId, 1L, today, today.plusDays(2)));
        long orderId = created.getOrderId();

        login(2, "STAFF");
        orderService.checkIn(orderId);
        BoardingOrderVO settled = orderService.checkOut(orderId, null);
        assertEquals(2, settled.getStatus());
        assertEquals(today, settled.getActualCheckoutDate());
        assertEquals(new BigDecimal("50.00"), settled.getActualAmount());
    }

    @Test
    void cancelOnlyPendingOrderAndOwnerIsolation() {
        long cageId = createCage("C-01", "60.00");
        login(4, "OWNER");
        LocalDate in = LocalDate.now().plusDays(1);
        BoardingOrderVO created = orderService.createOrder(orderRequest(cageId, 1L, in, in.plusDays(2)));

        login(6, "OWNER");
        BizException forbidden = assertThrows(BizException.class, () -> orderService.cancelOrder(created.getOrderId()));
        assertEquals(10003, forbidden.getCode());

        login(4, "OWNER");
        orderService.cancelOrder(created.getOrderId());
        assertEquals(4, orderStatus(created.getOrderId()));
        BizException repeated = assertThrows(BizException.class, () -> orderService.cancelOrder(created.getOrderId()));
        assertEquals(40003, repeated.getCode());

        login(4, "OWNER");
        assertEquals(1, orderService.pageOrders(1, 10, null, null).getTotal());
        login(6, "OWNER");
        assertEquals(0, orderService.pageOrders(1, 10, null, null).getTotal());
    }

    @Test
    void careLogRequiresCheckedInOrder() {
        long cageId = createCage("D-01", "70.00");
        login(4, "OWNER");
        LocalDate in = LocalDate.now().plusDays(1);
        BoardingOrderVO created = orderService.createOrder(orderRequest(cageId, 1L, in, in.plusDays(2)));

        login(2, "STAFF");
        CareLogCreateDTO log = new CareLogCreateDTO();
        log.setLogDate(LocalDate.now());
        log.setAppetiteStatus(1);
        log.setStoolStatus(1);
        log.setActivityNote("精神良好");
        BizException notCheckedIn = assertThrows(BizException.class,
                () -> careLogService.createLog(created.getOrderId(), log));
        assertEquals(40003, notCheckedIn.getCode());

        orderService.checkIn(created.getOrderId());
        CareLogVO saved = careLogService.createLog(created.getOrderId(), log);
        assertNotNull(saved.getLogId());

        List<CareLogVO> logs = careLogService.listLogs(created.getOrderId());
        assertEquals(1, logs.size());
        assertEquals("精神良好", logs.get(0).getActivityNote());
    }

    @Test
    void reviewRequiresCompletedOrderAndUniquePerOrder() {
        long cageId = createCage("E-01", "90.00");
        login(4, "OWNER");
        LocalDate in = LocalDate.now().plusDays(1);
        BoardingOrderVO created = orderService.createOrder(orderRequest(cageId, 1L, in, in.plusDays(2)));

        ReviewCreateDTO review = new ReviewCreateDTO();
        review.setOrderId(created.getOrderId());
        review.setRating(5);
        review.setContent("护理很细心");

        BizException notCompleted = assertThrows(BizException.class,
                () -> reviewService.createReview(review));
        assertEquals(40004, notCompleted.getCode());

        jdbc.update("UPDATE boarding_order SET status = 3 WHERE order_id = ?", created.getOrderId());
        ReviewVO saved = reviewService.createReview(review);
        assertNotNull(saved.getReviewId());

        BizException duplicated = assertThrows(BizException.class,
                () -> reviewService.createReview(review));
        assertEquals(40005, duplicated.getCode());

        ReviewPageVO page = reviewService.pageReviews(1, 10, null);
        assertEquals(1, page.getTotal().intValue());
        assertEquals(5.0, page.getAvgRating());
    }
}
