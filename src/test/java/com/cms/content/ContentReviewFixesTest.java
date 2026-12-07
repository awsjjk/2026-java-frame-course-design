package com.cms.content;

import com.cms.common.constant.ArticleStatusEnum;
import com.cms.common.constant.CommonConstants;
import com.cms.common.exception.BusinessException;
import com.cms.common.model.LoginUser;
import com.cms.content.dto.ArticleSaveDTO;
import com.cms.content.entity.CmsArticle;
import com.cms.content.entity.CmsArticleHistory;
import com.cms.content.entity.CmsAuditRecord;
import com.cms.content.entity.CmsCategory;
import com.cms.content.mapper.CmsArticleHistoryMapper;
import com.cms.content.mapper.CmsArticleMapper;
import com.cms.content.mapper.CmsAuditRecordMapper;
import com.cms.content.mapper.CmsCategoryMapper;
import com.cms.content.service.impl.ArticleAuditServiceImpl;
import com.cms.content.service.impl.ArticleServiceImpl;
import org.junit.After;
import org.junit.Assert;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 模块二审阅修复回归测试：
 * 1. 超长驳回理由（500字以内）写入历史快照自动截断至 200 字符，审核记录保留全文
 * 2. 状态机 CAS 并发冲突防护
 * 3. 文章 coverUrl 协议白名单校验
 * 4. 编辑撤回待审核文章（待审核 -> 草稿）
 */
public class ContentReviewFixesTest {

    @After
    public void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    public void testRejectLongRemarkTruncatedForHistoryOnly() {
        bindUser(2L, "chief", CommonConstants.ROLE_CHIEF_EDITOR);

        CmsArticle pending = new CmsArticle();
        pending.setId(100L);
        pending.setTitle("测试文章");
        pending.setContent("<p>正文</p>");
        pending.setAuthorId(3L);
        pending.setStatus(ArticleStatusEnum.PENDING_AUDIT.getCode());

        List<CmsAuditRecord> auditRecords = new ArrayList<>();
        List<CmsArticleHistory> histories = new ArrayList<>();

        ArticleAuditServiceImpl service = new ArticleAuditServiceImpl();
        ReflectionTestUtils.setField(service, "cmsArticleMapper", stubArticleMapper(pending, 1));
        ReflectionTestUtils.setField(service, "cmsAuditRecordMapper", stubAuditRecordMapper(auditRecords));
        ReflectionTestUtils.setField(service, "cmsArticleHistoryMapper", stubHistoryMapper(histories));

        StringBuilder longRemark = new StringBuilder();
        for (int i = 0; i < 40; i++) {
            longRemark.append("请补充权威数据来源与段落排版规范。");
        }
        String remark = longRemark.toString();
        Assert.assertTrue(remark.length() > 300);

        service.reject(100L, remark);

        Assert.assertEquals(1, auditRecords.size());
        Assert.assertEquals(remark, auditRecords.get(0).getRemark());
        Assert.assertEquals(1, histories.size());
        Assert.assertTrue("历史快照 remark 长度不得超过 200", histories.get(0).getRemark().length() <= 200);
        Assert.assertTrue(histories.get(0).getRemark().endsWith("..."));
    }

    @Test(expected = BusinessException.class)
    public void testAuditPassCasConflictThrows() {
        bindUser(2L, "chief", CommonConstants.ROLE_CHIEF_EDITOR);

        CmsArticle pending = new CmsArticle();
        pending.setId(101L);
        pending.setStatus(ArticleStatusEnum.PENDING_AUDIT.getCode());

        ArticleAuditServiceImpl service = new ArticleAuditServiceImpl();
        // CAS 更新返回 0，模拟已被另一审核员抢先处理
        ReflectionTestUtils.setField(service, "cmsArticleMapper", stubArticleMapper(pending, 0));

        service.pass(101L, null);
    }

    @Test
    public void testCoverUrlRejectsUnsafeProtocols() {
        bindUser(3L, "editor", CommonConstants.ROLE_EDITOR);

        CmsCategory enabledCat = new CmsCategory();
        enabledCat.setId(1L);
        enabledCat.setStatus(CommonConstants.STATUS_ENABLED);

        ArticleServiceImpl service = new ArticleServiceImpl();
        ReflectionTestUtils.setField(service, "cmsCategoryMapper", stubCategoryMapper(enabledCat));

        for (String badUrl : new String[]{"javascript:alert(1)", "data:image/png;base64,abc", "//evil.com/cover.jpg"}) {
            ArticleSaveDTO dto = new ArticleSaveDTO();
            dto.setTitle("测试标题");
            dto.setContent("<p>测试正文</p>");
            dto.setCategoryId(1L);
            dto.setCoverUrl(badUrl);
            try {
                service.createArticle(dto);
                Assert.fail("应拦截非法封面图地址: " + badUrl);
            } catch (BusinessException ex) {
                Assert.assertTrue(ex.getMessage().contains("封面图地址"));
            }
        }
    }

    @Test
    public void testWithdrawAuditTransitionsPendingToDraft() {
        bindUser(3L, "editor", CommonConstants.ROLE_EDITOR);

        CmsArticle pending = new CmsArticle();
        pending.setId(102L);
        pending.setTitle("待撤回文章");
        pending.setContent("<p>正文</p>");
        pending.setAuthorId(3L);
        pending.setStatus(ArticleStatusEnum.PENDING_AUDIT.getCode());

        List<CmsArticleHistory> histories = new ArrayList<>();
        ArticleServiceImpl service = new ArticleServiceImpl();
        ReflectionTestUtils.setField(service, "cmsArticleMapper", stubArticleMapper(pending, 1));
        ReflectionTestUtils.setField(service, "cmsArticleHistoryMapper", stubHistoryMapper(histories));

        service.withdrawAudit(102L);
        Assert.assertEquals(1, histories.size());
        Assert.assertEquals("撤回审核", histories.get(0).getRemark());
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

    private CmsArticleMapper stubArticleMapper(CmsArticle article, int casRows) {
        return (CmsArticleMapper) Proxy.newProxyInstance(
                CmsArticleMapper.class.getClassLoader(),
                new Class<?>[]{CmsArticleMapper.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "selectById":
                            return article;
                        case "updateStatusByIdIfMatch":
                        case "updateStatusById":
                            return casRows;
                        default:
                            return null;
                    }
                }
        );
    }

    private CmsCategoryMapper stubCategoryMapper(CmsCategory category) {
        return (CmsCategoryMapper) Proxy.newProxyInstance(
                CmsCategoryMapper.class.getClassLoader(),
                new Class<?>[]{CmsCategoryMapper.class},
                (proxy, method, args) -> "selectById".equals(method.getName()) ? category : null
        );
    }

    private CmsAuditRecordMapper stubAuditRecordMapper(List<CmsAuditRecord> collector) {
        return (CmsAuditRecordMapper) Proxy.newProxyInstance(
                CmsAuditRecordMapper.class.getClassLoader(),
                new Class<?>[]{CmsAuditRecordMapper.class},
                (proxy, method, args) -> {
                    if ("insert".equals(method.getName())) {
                        collector.add((CmsAuditRecord) args[0]);
                        return 1;
                    }
                    return null;
                }
        );
    }

    private CmsArticleHistoryMapper stubHistoryMapper(List<CmsArticleHistory> collector) {
        return (CmsArticleHistoryMapper) Proxy.newProxyInstance(
                CmsArticleHistoryMapper.class.getClassLoader(),
                new Class<?>[]{CmsArticleHistoryMapper.class},
                (proxy, method, args) -> {
                    if ("selectMaxVersionNum".equals(method.getName())) {
                        return 1;
                    }
                    if ("insert".equals(method.getName())) {
                        collector.add((CmsArticleHistory) args[0]);
                        return 1;
                    }
                    return null;
                }
        );
    }
}
