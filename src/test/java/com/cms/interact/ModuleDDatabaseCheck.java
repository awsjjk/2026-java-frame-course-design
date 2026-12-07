package com.cms.interact;

import static org.junit.Assert.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import com.cms.interact.service.*;
import com.fasterxml.jackson.databind.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import org.junit.*;
import org.springframework.context.support.ClassPathXmlApplicationContext;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.mock.web.*;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.XmlWebApplicationContext;

/** 隔离 H2 集成检查：通过 JUnitCore 显式运行，不访问用户的 MySQL。 运行时额外加入 h2.jar；生产 pom.xml 无需修改。 */
public class ModuleDDatabaseCheck {
  static ClassPathXmlApplicationContext root;
  static XmlWebApplicationContext web;
  static MockMvc mvc;
  static JdbcTemplate jdbc;
  static ObjectMapper json = new ObjectMapper();
  static Map<String, String> old = new HashMap<>();
  MockHttpSession admin;

  public static String dateFormat(Timestamp time, String pattern) {
    return time == null ? null : time.toLocalDateTime().toLocalDate().toString();
  }

  @BeforeClass
  public static void start() throws Exception {
    Class.forName("org.h2.Driver");
    String url = "jdbc:h2:mem:cms_d_check;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
    Map<String, String> props =
        Map.of(
            "jdbc.driver",
            "org.h2.Driver",
            "jdbc.url",
            url,
            "jdbc.username",
            "sa",
            "MYSQL_PASSWORD",
            "",
            "druid.initialSize",
            "1",
            "druid.minIdle",
            "1");
    props.forEach(
        (k, v) -> {
          old.put(k, System.getProperty(k));
          System.setProperty(k, v);
        });
    DriverManagerDataSource source = new DriverManagerDataSource(url, "sa", "");
    jdbc = new JdbcTemplate(source);
    try (Connection connection = source.getConnection()) {
      ScriptUtils.executeSqlScript(connection, new ClassPathResource("interact/schema-h2.sql"));
    }
    root = new ClassPathXmlApplicationContext("spring/spring-dao.xml", "spring/spring-service.xml");
    root.getBeansOfType(ThreadPoolTaskScheduler.class)
        .values()
        .forEach(ThreadPoolTaskScheduler::shutdown);
    web = new XmlWebApplicationContext();
    web.setParent(root);
    web.setServletContext(new MockServletContext());
    web.setConfigLocation("classpath:spring/spring-mvc.xml");
    web.refresh();
    mvc = MockMvcBuilders.webAppContextSetup(web).build();
  }

  @AfterClass
  public static void stop() {
    if (web != null) web.close();
    if (root != null) root.close();
    old.forEach(
        (k, v) -> {
          if (v == null) System.clearProperty(k);
          else System.setProperty(k, v);
        });
  }

  @Before
  public void reset() throws Exception {
    jdbc.update("DELETE FROM cms_comment");
    jdbc.update("DELETE FROM cms_article_history");
    jdbc.update("DELETE FROM cms_audit_record");
    jdbc.update("DELETE FROM cms_article");
    jdbc.update("DELETE FROM cms_sensitive_word");
    jdbc.update(
        "INSERT INTO cms_sensitive_word(word,replace_char,strategy)"
            + " VALUES('垃圾广告','***',1),('禁止测试','***',2)");
    root.getBean(SensitiveWordService.class).reload();
    admin = login("admin");
  }

  MockHttpSession login(String user) throws Exception {
    var result =
        mvc.perform(
                post("/api/auth/login")
                    .contentType("application/json")
                    .content("{\"username\":\"" + user + "\",\"password\":\"123456\"}"))
            .andReturn();
    assertEquals(
        result.getResponse().getContentAsString(),
        200,
        json.readTree(result.getResponse().getContentAsString()).path("code").asInt());
    return (MockHttpSession) result.getRequest().getSession(false);
  }

  JsonNode call(MockHttpServletRequestBuilder request, int code) throws Exception {
    var response = mvc.perform(request).andReturn().getResponse();
    JsonNode node = json.readTree(response.getContentAsString());
    assertEquals(response.getContentAsString(), code, node.path("code").asInt());
    return node.path("data");
  }

  MockHttpServletRequestBuilder body(MockHttpServletRequestBuilder req, Object body)
      throws Exception {
    return req.contentType("application/json").content(json.writeValueAsBytes(body));
  }

  long article(int status) {
    jdbc.update(
        "INSERT INTO"
            + " cms_article(title,content,category_id,author_id,status,create_by,update_by,publish_time)"
            + " VALUES('D集成文章','正文',1,1,?,'admin','admin',CURRENT_TIMESTAMP)",
        status);
    return jdbc.queryForObject("SELECT MAX(id) FROM cms_article", Long.class);
  }

  long comment(long id, long parent, String text) throws Exception {
    return call(
            body(
                post("/api/portal/comments"),
                Map.of("articleId", id, "parentId", parent, "nickname", "访客", "content", text)),
            200)
        .asLong();
  }

  @Test
  public void abcAndDControllersLoadWithRealPermissionAndAudit() throws Exception {
    call(get("/api/admin/comments"), 401);
    call(get("/api/admin/comments").session(admin).param("pageNum", "bad"), 400);
    call(get("/api/admin/comments").session(login("editor")), 403);
    call(get("/api/admin/categories").session(admin), 200);
    call(get("/api/admin/site/config").session(admin), 200);
    call(
        body(post("/api/admin/sensitive").session(admin), Map.of("word", "新词", "strategy", 1)),
        200);
    assertTrue(
        jdbc.queryForObject("SELECT COUNT(*) FROM sys_oper_log WHERE module='互动风控'", Integer.class)
            > 0);
    for (String path :
        List.of(
            "/admin/cms/comments",
            "/admin/cms/sensitive",
            "/admin/cms/recycle",
            "/admin/interact/dashboard")) {
      var response = mvc.perform(get(path).session(admin)).andReturn();
      assertEquals(200, response.getResponse().getStatus());
      assertEquals("interact/workspace", response.getModelAndView().getViewName());
    }
  }

  @Test
  public void realBWorkflowPublishesForCAndAcceptsDComments() throws Exception {
    long id =
        call(
                body(
                    post("/api/admin/articles").session(admin),
                    Map.of("title", "跨模块文章", "content", "<p>正文</p>", "categoryId", 1)),
                200)
            .asLong();
    call(put("/api/admin/articles/" + id + "/submit").session(admin), 200);
    call(body(put("/api/admin/audits/" + id + "/pass").session(admin), Map.of()), 200);
    assertEquals(
        2,
        jdbc.queryForObject("SELECT status FROM cms_article WHERE id=?", Integer.class, id)
            .intValue());
    comment(id, 0, "跨模块留言");
    var response = mvc.perform(get("/portal/article/" + id)).andReturn();
    assertEquals(200, response.getResponse().getStatus());
    assertEquals("portal/detail", response.getModelAndView().getViewName());
    assertEquals(
        1,
        call(get("/api/portal/comments").param("articleId", String.valueOf(id)), 200)
            .path("records")
            .size());
    call(get("/api/admin/dashboard/stats").session(admin), 200);
  }

  @Test
  public void commentsAreFilteredNestedAndHiddenTogether() throws Exception {
    long id = article(2),
        rootId = comment(id, 0, "垃圾广告 <b>讨论</b>"),
        replyId = comment(id, rootId, "一层回复");
    comment(id, replyId, "二层回复");
    JsonNode page = call(get("/api/portal/comments").param("articleId", String.valueOf(id)), 200);
    assertEquals("*** 讨论", page.at("/records/0/content").asText());
    assertEquals(2, page.at("/records/0/replies").size());
    call(
        body(
            post("/api/portal/comments"),
            Map.of("articleId", id, "nickname", "访客", "content", "禁止测试")),
        400);
    call(
        body(put("/api/admin/comments/" + rootId + "/status").session(admin), Map.of("status", 0)),
        200);
    assertEquals(
        0,
        call(get("/api/portal/comments").param("articleId", String.valueOf(id)), 200)
            .path("records")
            .size());
    call(
        body(put("/api/admin/comments/" + rootId + "/status").session(admin), Map.of("status", 1)),
        200);
    call(delete("/api/admin/comments/" + rootId).session(admin), 200);
    assertEquals(
        0, jdbc.queryForObject("SELECT COUNT(*) FROM cms_comment", Integer.class).intValue());
  }

  @Test
  public void invalidArticleCrossReplyAndDtoCannotWrite() throws Exception {
    long id = article(2), other = article(2), rootId = comment(other, 0, "另一文章");
    call(
        body(
            post("/api/portal/comments"),
            Map.of("articleId", id, "parentId", rootId, "nickname", "访客", "content", "越界")),
        400);
    call(
        body(
            post("/api/portal/comments"),
            Map.of("articleId", article(0), "nickname", "访客", "content", "草稿评论")),
        404);
    call(
        body(
            post("/api/portal/comments"),
            Map.of("articleId", id, "nickname", " ", "content", "内容")),
        400);
    call(
        get("/api/portal/comments")
            .param("articleId", String.valueOf(id))
            .param("pageSize", "1000"),
        400);
  }

  @Test
  public void dictionaryCommitAndImportRollbackAreEffective() throws Exception {
    long article = article(2);
    long id =
        call(
                body(
                    post("/api/admin/sensitive").session(admin),
                    Map.of("word", "实时拦截", "strategy", 2)),
                200)
            .asLong();
    call(
        body(
            post("/api/portal/comments"),
            Map.of("articleId", article, "nickname", "访客", "content", "实时拦截")),
        400);
    call(
        body(
            put("/api/admin/sensitive/" + id).session(admin),
            Map.of("word", "实时拦截", "strategy", 1, "replaceChar", "[已过滤]")),
        200);
    comment(article, 0, "实时拦截");
    assertEquals("[已过滤]", jdbc.queryForObject("SELECT content FROM cms_comment", String.class));
    call(
        body(
            post("/api/admin/sensitive/import").session(admin),
            Map.of(
                "words",
                List.of(
                    Map.of("word", "暂存词", "strategy", 2), Map.of("word", "垃圾广告", "strategy", 1)))),
        400);
    assertEquals(
        0,
        jdbc.queryForObject(
                "SELECT COUNT(*) FROM cms_sensitive_word WHERE word='暂存词'", Integer.class)
            .intValue());
    comment(article, 0, "暂存词");
    call(delete("/api/admin/sensitive/" + id).session(admin), 200);
    comment(article, 0, "实时拦截");
  }

  @Test
  public void schedulerIsIdempotentAndDoesNotPublishExpiredOrDeleted() throws Exception {
    long due = article(4), deleted = article(4), expired = article(4);
    LocalDateTime now = LocalDateTime.of(2030, 1, 1, 12, 0);
    jdbc.update("UPDATE cms_article SET publish_time=?", Timestamp.valueOf(now.minusMinutes(1)));
    jdbc.update("UPDATE cms_article SET is_deleted=1 WHERE id=?", deleted);
    jdbc.update(
        "UPDATE cms_article SET expire_time=? WHERE id=?",
        Timestamp.valueOf(now.minusSeconds(1)),
        expired);
    ArticleScheduleService service = root.getBean(ArticleScheduleService.class);
    assertEquals(1, service.publish(now));
    assertEquals(0, service.publish(now));
    assertEquals(1, service.offline(now));
    assertEquals(0, service.offline(now));
    assertEquals(
        2,
        jdbc.queryForObject("SELECT status FROM cms_article WHERE id=?", Integer.class, due)
            .intValue());
    assertEquals(
        2,
        jdbc.queryForObject("SELECT version FROM cms_article WHERE id=?", Integer.class, due)
            .intValue());
    assertEquals(
        4,
        jdbc.queryForObject("SELECT status FROM cms_article WHERE id=?", Integer.class, deleted)
            .intValue());
    assertEquals(
        5,
        jdbc.queryForObject("SELECT status FROM cms_article WHERE id=?", Integer.class, expired)
            .intValue());
    jdbc.update("UPDATE cms_article SET expire_time=? WHERE id=?", Timestamp.valueOf(now), due);
    assertEquals(1, service.offline(now));
  }

  @Test
  public void realBDeleteAndDRestoreKeepHistoryAndResetTimers() throws Exception {
    long id = article(0);
    jdbc.update("UPDATE cms_article SET expire_time=CURRENT_TIMESTAMP WHERE id=?", id);
    call(delete("/api/admin/articles/" + id).session(admin), 200);
    assertEquals(
        1, call(get("/api/admin/recycle/articles").session(admin), 200).path("total").asInt());
    call(
        body(
            post("/api/admin/recycle/articles/restore").session(admin), Map.of("ids", List.of(id))),
        200);
    assertEquals(
        0,
        jdbc.queryForObject("SELECT is_deleted FROM cms_article WHERE id=?", Integer.class, id)
            .intValue());
    assertEquals(
        0,
        jdbc.queryForObject("SELECT status FROM cms_article WHERE id=?", Integer.class, id)
            .intValue());
    assertNull(
        jdbc.queryForObject(
            "SELECT publish_time FROM cms_article WHERE id=?", Timestamp.class, id));
    assertNull(
        jdbc.queryForObject("SELECT expire_time FROM cms_article WHERE id=?", Timestamp.class, id));
  }

  @Test
  public void permanentDeleteCleansChildrenAndBatchConflictRollsBack() throws Exception {
    long id = article(2);
    comment(id, 0, "待删除");
    jdbc.update(
        "INSERT INTO cms_article_history(article_id,version_num,title,content,remark)"
            + " VALUES(?,1,'历史','正文','历史')",
        id);
    jdbc.update(
        "INSERT INTO cms_audit_record(article_id,auditor_id,audit_result) VALUES(?,1,1)", id);
    jdbc.update("UPDATE cms_article SET is_deleted=1 WHERE id=?", id);
    long count = jdbc.queryForObject("SELECT COUNT(*) FROM cms_media", Long.class);
    call(
        body(
            delete("/api/admin/recycle/articles/permanent").session(admin),
            Map.of("ids", List.of(id, 999999))),
        409);
    assertEquals(
        1,
        jdbc.queryForObject("SELECT COUNT(*) FROM cms_article WHERE id=?", Integer.class, id)
            .intValue());
    call(
        body(
            delete("/api/admin/recycle/articles/permanent").session(admin),
            Map.of("ids", List.of(id))),
        200);
    for (String table : List.of("cms_article_history", "cms_audit_record", "cms_comment"))
      assertEquals(
          0,
          jdbc.queryForObject(
                  "SELECT COUNT(*) FROM " + table + " WHERE article_id=?", Integer.class, id)
              .intValue());
    assertEquals(
        count, jdbc.queryForObject("SELECT COUNT(*) FROM cms_media", Long.class).longValue());
  }

  @Test
  public void dashboardUsesRealTotalsAndFillsThirtyDays() throws Exception {
    long id = article(2);
    article(1);
    comment(id, 0, "统计评论");
    jdbc.update("UPDATE cms_article SET view_count=8 WHERE id=?", id);
    JsonNode data = call(get("/api/admin/dashboard/stats").session(admin).param("days", "30"), 200);
    assertEquals(1, data.path("publishedCount").asInt());
    assertEquals(1, data.path("pendingCount").asInt());
    assertEquals(8, data.path("totalViews").asInt());
    assertEquals(1, data.path("todayComments").asInt());
    assertEquals(30, data.path("trend").size());
    assertEquals(1, data.path("categories").get(0).path("value").asInt());
    call(get("/api/admin/dashboard/stats").session(admin).param("days", "6"), 400);
  }

  @Test
  public void partialPermanentFailureRollsBackAllChildren() throws Exception {
    long id = article(2);
    comment(id, 0, "事务保护");
    jdbc.update(
        "INSERT INTO cms_article_history(article_id,version_num,title,content)"
            + " VALUES(?,1,'历史','正文')",
        id);
    jdbc.update("UPDATE cms_article SET is_deleted=1 WHERE id=?", id);
    jdbc.execute("CREATE TABLE cms_d_delete_guard(article_id BIGINT REFERENCES cms_article(id))");
    try {
      jdbc.update("INSERT INTO cms_d_delete_guard VALUES(?)", id);
      assertThrows(
          org.springframework.dao.DataIntegrityViolationException.class,
          () -> root.getBean(RecycleService.class).permanent(List.of(id)));
      assertEquals(
          1,
          jdbc.queryForObject(
                  "SELECT COUNT(*) FROM cms_comment WHERE article_id=?", Integer.class, id)
              .intValue());
      assertEquals(
          1,
          jdbc.queryForObject(
                  "SELECT COUNT(*) FROM cms_article_history WHERE article_id=?", Integer.class, id)
              .intValue());
    } finally {
      jdbc.execute("DROP TABLE cms_d_delete_guard");
    }
  }

  @Test
  public void concurrentRestoreSucceedsOnlyOnce() throws Exception {
    long id = article(0);
    jdbc.update("UPDATE cms_article SET is_deleted=1 WHERE id=?", id);
    var executor = java.util.concurrent.Executors.newFixedThreadPool(2);
    var start = new java.util.concurrent.CountDownLatch(1);
    java.util.concurrent.Callable<Integer> restore =
        () -> {
          start.await();
          try {
            return root.getBean(RecycleService.class).restore(List.of(id));
          } catch (com.cms.common.exception.BusinessException expected) {
            return 0;
          }
        };
    try {
      var first = executor.submit(restore);
      var second = executor.submit(restore);
      start.countDown();
      assertEquals(
          1,
          first.get(10, java.util.concurrent.TimeUnit.SECONDS)
              + second.get(10, java.util.concurrent.TimeUnit.SECONDS));
      assertEquals(
          2,
          jdbc.queryForObject("SELECT version FROM cms_article WHERE id=?", Integer.class, id)
              .intValue());
    } finally {
      executor.shutdownNow();
    }
  }
}
