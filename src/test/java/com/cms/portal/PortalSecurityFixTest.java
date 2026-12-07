package com.cms.portal;

import com.cms.common.constant.CommonConstants;
import com.cms.common.exception.BusinessException;
import com.cms.common.exception.ForbiddenException;
import com.cms.common.model.LoginUser;
import com.cms.portal.dto.BannerSaveDTO;
import com.cms.portal.entity.CmsMedia;
import com.cms.portal.mapper.CmsMediaMapper;
import com.cms.portal.service.impl.CmsMediaServiceImpl;
import com.cms.portal.service.impl.CmsSiteConfigServiceImpl;
import org.junit.After;
import org.junit.Assert;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;

/**
 * 模块三安全与事务修复回归测试：
 * 1. 内容编辑仅可删除本人上传的媒资，禁止越权删除他人素材
 * 2. 媒资物理文件仅在事务提交后清理，避免回滚导致破图
 * 3. 轮播/公告 linkUrl 协议白名单校验（拒绝 javascript: 与 // 协议相对外链）
 */
public class PortalSecurityFixTest {

    @After
    public void tearDown() {
        RequestContextHolder.resetRequestAttributes();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test(expected = ForbiddenException.class)
    public void testEditorCannotDeleteOthersMedia() {
        bindUser("editor1", CommonConstants.ROLE_EDITOR);

        CmsMedia otherMedia = new CmsMedia();
        otherMedia.setId(10L);
        otherMedia.setFileName("banner.png");
        otherMedia.setFileUrl("/uploads/2026/12/07/banner.png");
        otherMedia.setCreateBy("admin");

        CmsMediaServiceImpl service = new CmsMediaServiceImpl();
        ReflectionTestUtils.setField(service, "cmsMediaMapper", stubMediaMapper(otherMedia));

        service.deleteMedia(10L);
    }

    @Test
    public void testMediaPhysicalFileDeletedOnlyAfterTransactionCommit() throws Exception {
        bindUser("editor1", CommonConstants.ROLE_EDITOR);

        Path tempDir = Files.createTempDirectory("cms-media-tx-test");
        Path file = tempDir.resolve("demo.png");
        Files.write(file, new byte[]{1, 2, 3});

        CmsMedia ownMedia = new CmsMedia();
        ownMedia.setId(11L);
        ownMedia.setFileName("demo.png");
        ownMedia.setFileUrl("/uploads/demo.png");
        ownMedia.setFilePath("demo.png");
        ownMedia.setCreateBy("editor1");

        CmsMediaServiceImpl service = new CmsMediaServiceImpl();
        ReflectionTestUtils.setField(service, "cmsMediaMapper", stubMediaMapper(ownMedia));
        ReflectionTestUtils.setField(service, "uploadDir", tempDir.toString());

        TransactionSynchronizationManager.initSynchronization();
        service.deleteMedia(11L);

        // 事务尚未提交，物理文件必须仍在磁盘上
        Assert.assertTrue("事务提交前不应提前删除物理文件", Files.exists(file));

        // 模拟事务提交触发 afterCommit
        TransactionSynchronizationManager.getSynchronizations().forEach(s -> s.afterCommit());
        Assert.assertFalse("事务提交后应清理物理文件", Files.exists(file));
        Files.deleteIfExists(tempDir);
    }

    @Test
    public void testBannerLinkUrlRejectsUnsafeProtocols() {
        CmsSiteConfigServiceImpl service = new CmsSiteConfigServiceImpl();

        for (String badUrl : new String[]{"javascript:alert(1)", "JAVASCRIPT:void(0)", "//evil.com/phish", "data:text/html,1"}) {
            BannerSaveDTO dto = new BannerSaveDTO();
            dto.setType("notice");
            dto.setTitle("测试公告");
            dto.setConfigValue("正常公告正文");
            dto.setLinkUrl(badUrl);
            try {
                service.createBanner(dto);
                Assert.fail("应拦截非法跳转链接: " + badUrl);
            } catch (BusinessException ex) {
                Assert.assertTrue(ex.getMessage().contains("跳转链接"));
            }
        }
    }

    private void bindUser(String username, String roleKey) {
        MockHttpServletRequest req = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        LoginUser user = new LoginUser();
        user.setUserId(99L);
        user.setUsername(username);
        user.setNickname(username);
        user.setRoleKeys(Collections.singleton(roleKey));
        session.setAttribute(CommonConstants.SESSION_LOGIN_USER, user);
        req.setSession(session);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(req));
    }

    private CmsMediaMapper stubMediaMapper(CmsMedia media) {
        return (CmsMediaMapper) Proxy.newProxyInstance(
                CmsMediaMapper.class.getClassLoader(),
                new Class<?>[]{CmsMediaMapper.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "selectById":
                            return media;
                        case "countArticleReferences":
                        case "countSiteConfigReferences":
                            return 0;
                        case "deleteById":
                            return 1;
                        default:
                            return null;
                    }
                }
        );
    }
}
