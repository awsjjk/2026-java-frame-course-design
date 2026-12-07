package com.cms.interact.service;

import static org.junit.Assert.*;

import com.cms.common.constant.CommonConstants;
import com.cms.common.model.LoginUser;
import com.cms.interact.mapper.InteractMapper;
import com.cms.interact.mapper.SensitiveWordMapper;
import com.cms.interact.vo.DashboardStatsVO;
import java.lang.reflect.Proxy;
import java.util.*;
import org.junit.After;
import org.junit.Test;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 模块四审阅修复回归测试：
 * 1. 数据看板按角色区分：内容编辑仅查个人概览（authorId），主编/超管查全站（authorId=null）
 * 2. SensitiveWordService.afterPropertiesSet 启动阶段查库异常时优雅降级不阻断容器启动
 */
public class InteractReviewFixesTest {

  @After
  public void tearDown() {
    RequestContextHolder.resetRequestAttributes();
  }

  @Test
  public void dashboardScopesToEditorAuthorIdAndFullSiteForAdmin() {
    List<Object> capturedAuthorIds = new ArrayList<>();
    InteractMapper mapper =
        (InteractMapper)
            Proxy.newProxyInstance(
                InteractMapper.class.getClassLoader(),
                new Class<?>[] {InteractMapper.class},
                (proxy, method, args) -> {
                  String name = method.getName();
                  if ("counters".equals(name)) {
                    capturedAuthorIds.add(args[2]);
                    return new DashboardStatsVO();
                  }
                  if ("trend".equals(name)) {
                    capturedAuthorIds.add(args[2]);
                    return Collections.emptyList();
                  }
                  if ("categories".equals(name) || "hotArticles".equals(name)) {
                    capturedAuthorIds.add(args[0]);
                    return Collections.emptyList();
                  }
                  return null;
                });

    DashboardService service = new DashboardService(mapper);

    // 1. 内容编辑 -> 传入本人 userId
    bindUser(3L, "editor", CommonConstants.ROLE_EDITOR);
    service.stats(7);
    assertEquals(Arrays.asList(3L, 3L, 3L, 3L), capturedAuthorIds);

    // 2. 超级管理员 -> 传入 null（全站统计）
    capturedAuthorIds.clear();
    bindUser(1L, "admin", CommonConstants.ROLE_ADMIN);
    service.stats(7);
    assertEquals(Arrays.asList(null, null, null, null), capturedAuthorIds);
  }

  @Test
  public void sensitiveWordStartupDegradesGracefullyWhenDbUnavailable() {
    SensitiveWordMapper failingMapper =
        (SensitiveWordMapper)
            Proxy.newProxyInstance(
                SensitiveWordMapper.class.getClassLoader(),
                new Class<?>[] {SensitiveWordMapper.class},
                (proxy, method, args) -> {
                  throw new RuntimeException("Simulated DB unavailable");
                });
    SensitiveWordService service =
        new SensitiveWordService(failingMapper, new DataSourceTransactionManager());
    service.afterPropertiesSet();
    assertEquals("普通评论", service.filter("普通评论"));
  }

  private void bindUser(Long userId, String username, String roleKey) {
    MockHttpServletRequest req = new MockHttpServletRequest();
    MockHttpSession session = new MockHttpSession();
    LoginUser user = new LoginUser();
    user.setUserId(userId);
    user.setUsername(username);
    user.setNickname(username);
    user.setRoleKeys(Collections.singleton(roleKey));
    session.setAttribute(CommonConstants.SESSION_LOGIN_USER, user);
    req.setSession(session);
    RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(req));
  }
}
