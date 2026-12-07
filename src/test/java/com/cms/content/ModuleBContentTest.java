package com.cms.content;

import com.cms.common.constant.ArticleStatusEnum;
import com.cms.common.constant.CommonConstants;
import com.cms.common.exception.BusinessException;
import com.cms.common.exception.OptimisticLockException;
import com.cms.common.model.LoginUser;
import com.cms.content.dto.ArticleSaveDTO;
import com.cms.content.entity.CmsArticle;
import com.cms.content.entity.CmsCategory;
import com.cms.content.mapper.CmsArticleHistoryMapper;
import com.cms.content.mapper.CmsArticleMapper;
import com.cms.content.mapper.CmsAuditRecordMapper;
import com.cms.content.mapper.CmsCategoryMapper;
import com.cms.content.service.impl.ArticleAuditServiceImpl;
import com.cms.content.service.impl.ArticleServiceImpl;
import com.cms.content.service.impl.CategoryServiceImpl;
import com.cms.content.vo.CategoryVO;
import org.junit.After;
import org.junit.Assert;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 模块二（内容采编）核心逻辑单元测试：
 * <ul>
 *     <li>分类树内存组装与删除保护；</li>
 *     <li>文章编辑的乐观锁冲突检测与越权拦截；</li>
 *     <li>审核通过的状态分流（立即发布 / 定时待发）与驳回理由必填。</li>
 * </ul>
 * 全部通过打桩 Mapper + 反射注入实现，不依赖数据库与 Spring 容器。
 */
public class ModuleBContentTest {

    @After
    public void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    // ------------------------------------------------------------------
    // 分类
    // ------------------------------------------------------------------

    @Test
    public void testCategoryTreeAssembly() {
        List<CmsCategory> rows = new ArrayList<>();
        rows.add(category(1L, 0L, "技术", 1, 1));
        rows.add(category(2L, 1L, "后端", 2, 1));
        rows.add(category(3L, 1L, "前端", 3, 1));
        rows.add(category(4L, 2L, "Spring", 4, 0));

        CategoryServiceImpl service = new CategoryServiceImpl();
        ReflectionTestUtils.setField(service, "cmsCategoryMapper",
                stub(CmsCategoryMapper.class, map("selectAllOrdered", rows)));

        List<CategoryVO> tree = service.listTree(false);

        Assert.assertEquals("顶级分类只应有 1 个", 1, tree.size());
        CategoryVO root = tree.get(0);
        Assert.assertEquals("技术", root.getName());
        Assert.assertEquals("技术下应有 2 个子分类", 2, root.getChildren().size());

        CategoryVO backend = root.getChildren().get(0);
        Assert.assertEquals("后端", backend.getName());
        Assert.assertEquals("后端下应有 1 个子分类", 1, backend.getChildren().size());
        Assert.assertEquals("Spring", backend.getChildren().get(0).getName());
    }

    @Test
    public void testOnlyEnabledTreeFiltersDisabled() {
        List<CmsCategory> rows = new ArrayList<>();
        rows.add(category(1L, 0L, "技术", 1, 1));
        rows.add(category(2L, 1L, "停用分类", 2, 0));

        CategoryServiceImpl service = new CategoryServiceImpl();
        ReflectionTestUtils.setField(service, "cmsCategoryMapper",
                stub(CmsCategoryMapper.class, map("selectAllOrdered", rows)));

        List<CategoryVO> tree = service.listTree(true);

        Assert.assertEquals(1, tree.size());
        Assert.assertTrue("禁用分类不应出现在启用树中", tree.get(0).getChildren().isEmpty());
    }

    @Test
    public void testDeleteCategoryRejectedWhenArticlesExist() {
        CategoryServiceImpl service = new CategoryServiceImpl();
        Map<String, Object> stubs = new HashMap<>();
        stubs.put("selectById", category(1L, 0L, "技术", 1, 1));
        stubs.put("countChildren", 0L);
        stubs.put("countArticlesIncludingDeleted", 2L);

        ReflectionTestUtils.setField(service, "cmsCategoryMapper", stub(CmsCategoryMapper.class, stubs));

        try {
            service.deleteCategory(1L);
            Assert.fail("分类下存在文章时应拒绝删除");
        } catch (BusinessException e) {
            Assert.assertTrue(e.getMessage().contains("2 篇文章"));
        }
    }

    // ------------------------------------------------------------------
    // 文章编辑
    // ------------------------------------------------------------------

    @Test(expected = OptimisticLockException.class)
    public void testUpdateArticleDetectsOptimisticLockConflict() {
        bindUser(9L, "editor1", CommonConstants.ROLE_EDITOR);

        CmsArticle current = new CmsArticle();
        current.setId(5L);
        current.setTitle("旧标题");
        current.setAuthorId(9L);
        current.setStatus(ArticleStatusEnum.DRAFT.getCode());
        current.setVersion(3);
        current.setContent("<p>旧正文</p>");

        ArticleServiceImpl service = new ArticleServiceImpl();
        ReflectionTestUtils.setField(service, "cmsArticleMapper",
                stub(CmsArticleMapper.class, map("selectById", current)));
        ReflectionTestUtils.setField(service, "cmsCategoryMapper",
                stub(CmsCategoryMapper.class, map("selectById", category(1L, 0L, "技术", 1, 1))));
        ReflectionTestUtils.setField(service, "cmsArticleHistoryMapper",
                stub(CmsArticleHistoryMapper.class, map("selectMaxVersionNum", 0)));

        ArticleSaveDTO dto = new ArticleSaveDTO();
        dto.setTitle("新标题");
        dto.setContent("<p>新正文</p>");
        dto.setCategoryId(1L);
        dto.setVersion(3);

        // updateById 打桩默认返回 0，模拟版本号已被他人推进
        service.updateArticle(5L, dto);
    }

    @Test
    public void testUpdateArticleRejectsWhenVersionMissing() {
        bindUser(9L, "editor1", CommonConstants.ROLE_EDITOR);

        CmsArticle current = new CmsArticle();
        current.setId(5L);
        current.setAuthorId(9L);
        current.setStatus(ArticleStatusEnum.DRAFT.getCode());
        current.setVersion(3);

        ArticleServiceImpl service = new ArticleServiceImpl();
        ReflectionTestUtils.setField(service, "cmsArticleMapper",
                stub(CmsArticleMapper.class, map("selectById", current)));
        ReflectionTestUtils.setField(service, "cmsCategoryMapper",
                stub(CmsCategoryMapper.class, map("selectById", category(1L, 0L, "技术", 1, 1))));

        ArticleSaveDTO dto = new ArticleSaveDTO();
        dto.setTitle("新标题");
        dto.setContent("<p>新正文</p>");
        dto.setCategoryId(1L);

        try {
            service.updateArticle(5L, dto);
            Assert.fail("缺少版本号时应拒绝更新");
        } catch (BusinessException e) {
            Assert.assertTrue(e.getMessage().contains("版本号"));
        }
    }

    @Test
    public void testUpdateArticleForbiddenForOthersArticle() {
        bindUser(9L, "editor1", CommonConstants.ROLE_EDITOR);

        CmsArticle current = new CmsArticle();
        current.setId(5L);
        current.setAuthorId(77L);
        current.setStatus(ArticleStatusEnum.DRAFT.getCode());
        current.setVersion(1);

        ArticleServiceImpl service = new ArticleServiceImpl();
        ReflectionTestUtils.setField(service, "cmsArticleMapper",
                stub(CmsArticleMapper.class, map("selectById", current)));

        ArticleSaveDTO dto = new ArticleSaveDTO();
        dto.setTitle("越权标题");
        dto.setContent("<p>正文</p>");
        dto.setCategoryId(1L);
        dto.setVersion(1);

        try {
            service.updateArticle(5L, dto);
            Assert.fail("编辑不应能修改他人署名的文章");
        } catch (BusinessException e) {
            Assert.assertTrue(e.getMessage().contains("无权"));
        }
    }

    // ------------------------------------------------------------------
    // 审核
    // ------------------------------------------------------------------

    @Test
    public void testPassWithFuturePublishTimeSchedules() {
        bindUser(1L, "admin", CommonConstants.ROLE_ADMIN);
        Map<String, Object> captured = new HashMap<>();

        ArticleAuditServiceImpl service = new ArticleAuditServiceImpl();
        ReflectionTestUtils.setField(service, "cmsArticleMapper",
                stub(CmsArticleMapper.class, map("selectById", pendingArticle()), captured));
        ReflectionTestUtils.setField(service, "cmsAuditRecordMapper",
                stub(CmsAuditRecordMapper.class, new HashMap<>()));
        ReflectionTestUtils.setField(service, "cmsArticleHistoryMapper",
                stub(CmsArticleHistoryMapper.class, map("selectMaxVersionNum", 1)));

        LocalDateTime future = LocalDateTime.now().plusDays(2);
        service.pass(5L, future);

        Assert.assertEquals("未来时间应进入定时待发", ArticleStatusEnum.SCHEDULED.getCode(), captured.get("status"));
        Assert.assertEquals(future, captured.get("publishTime"));
    }

    @Test
    public void testPassWithoutPublishTimePublishesImmediately() {
        bindUser(1L, "admin", CommonConstants.ROLE_ADMIN);
        Map<String, Object> captured = new HashMap<>();

        ArticleAuditServiceImpl service = new ArticleAuditServiceImpl();
        ReflectionTestUtils.setField(service, "cmsArticleMapper",
                stub(CmsArticleMapper.class, map("selectById", pendingArticle()), captured));
        ReflectionTestUtils.setField(service, "cmsAuditRecordMapper",
                stub(CmsAuditRecordMapper.class, new HashMap<>()));
        ReflectionTestUtils.setField(service, "cmsArticleHistoryMapper",
                stub(CmsArticleHistoryMapper.class, map("selectMaxVersionNum", 1)));

        service.pass(5L, null);

        Assert.assertEquals("留空应立即发布", ArticleStatusEnum.PUBLISHED.getCode(), captured.get("status"));
        Assert.assertNotNull(captured.get("publishTime"));
    }

    @Test
    public void testRejectRequiresRemark() {
        bindUser(1L, "admin", CommonConstants.ROLE_ADMIN);

        ArticleAuditServiceImpl service = new ArticleAuditServiceImpl();
        ReflectionTestUtils.setField(service, "cmsArticleMapper",
                stub(CmsArticleMapper.class, map("selectById", pendingArticle())));

        try {
            service.reject(5L, "   ");
            Assert.fail("空驳回理由应被拒绝");
        } catch (BusinessException e) {
            Assert.assertTrue(e.getMessage().contains("驳回理由"));
        }
    }

    @Test
    public void testAuditForbiddenWithoutPerm() {
        bindUser(9L, "editor1", CommonConstants.ROLE_EDITOR);

        ArticleAuditServiceImpl service = new ArticleAuditServiceImpl();
        ReflectionTestUtils.setField(service, "cmsArticleMapper",
                stub(CmsArticleMapper.class, new HashMap<>()));

        try {
            service.pagePendingAudits(1, 10, null);
            Assert.fail("普通编辑不应能访问审核台");
        } catch (BusinessException e) {
            Assert.assertTrue(e.getMessage().contains("审核权限"));
        }
    }

    // ------------------------------------------------------------------
    // 测试脚手架
    // ------------------------------------------------------------------

    private static Map<String, Object> map(String key, Object value) {
        Map<String, Object> stubs = new HashMap<>();
        stubs.put(key, value);
        return stubs;
    }

    private static CmsCategory category(Long id, Long parentId, String name, Integer sortOrder, Integer status) {
        CmsCategory category = new CmsCategory();
        category.setId(id);
        category.setParentId(parentId);
        category.setName(name);
        category.setSortOrder(sortOrder);
        category.setStatus(status);
        return category;
    }

    private static CmsArticle pendingArticle() {
        CmsArticle article = new CmsArticle();
        article.setId(5L);
        article.setTitle("待审文章");
        article.setAuthorId(9L);
        article.setStatus(ArticleStatusEnum.PENDING_AUDIT.getCode());
        article.setVersion(2);
        article.setContent("<p>正文</p>");
        return article;
    }

    private static void bindUser(Long userId, String username, String roleKey) {
        LoginUser user = new LoginUser();
        user.setUserId(userId);
        user.setUsername(username);
        user.setNickname(username);
        user.getRoleKeys().add(roleKey);

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(CommonConstants.SESSION_LOGIN_USER, user);
        request.setSession(session);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    /**
     * 基于 JDK 动态代理的 Mapper 打桩：命中 returns 中的方法名返回指定值，
     * updateStatusById 调用若传入 captured 则记录状态与发布时间并返回 1，
     * 其余方法返回基本类型默认值或 null。
     */
    @SuppressWarnings("unchecked")
    private static <T> T stub(Class<T> type, Map<String, Object> returns) {
        return stub(type, returns, null);
    }

    @SuppressWarnings("unchecked")
    private static <T> T stub(Class<T> type, Map<String, Object> returns, Map<String, Object> captured) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class[]{type}, (proxy, method, args) -> {
            String name = method.getName();
            if ("toString".equals(name)) {
                return type.getSimpleName() + "Stub";
            }
            if ("hashCode".equals(name)) {
                return System.identityHashCode(proxy);
            }
            if ("equals".equals(name)) {
                return proxy == args[0];
            }
            if (returns != null && returns.containsKey(name)) {
                return returns.get(name);
            }
            if (captured != null && "updateStatusById".equals(name) && args != null && args.length == 3) {
                captured.put("status", args[1]);
                captured.put("publishTime", args[2]);
                return 1;
            }
            if (captured != null && "updateStatusByIdIfMatch".equals(name) && args != null && args.length == 4) {
                captured.put("expectedStatus", args[1]);
                captured.put("status", args[2]);
                captured.put("publishTime", args[3]);
                return 1;
            }
            Class<?> returnType = method.getReturnType();
            if (returnType == int.class) {
                return 0;
            }
            if (returnType == long.class) {
                return 0L;
            }
            if (returnType == boolean.class) {
                return false;
            }
            if (returnType == Integer.class) {
                return 0;
            }
            if (returnType == Long.class) {
                return 0L;
            }
            return null;
        });
    }
}
