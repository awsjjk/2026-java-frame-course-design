package com.cms.portal;

import com.cms.portal.constant.MediaType;
import com.cms.portal.constant.PortalConstants;
import org.junit.Assert;
import org.junit.Test;

/**
 * 媒资上传白名单与站点配置常量单元测试。
 * <p>
 * 覆盖模块三最核心的安全约束：后缀白名单、分类型大小上限与站点配置键白名单。
 */
public class PortalMediaTypeTest {

    @Test
    public void testExtensionExtraction() {
        Assert.assertEquals("jpg", MediaType.extensionOf("photo.JPG"));
        Assert.assertEquals("png", MediaType.extensionOf("C:\\fakepath\\照片.PNG"));
        Assert.assertEquals("pdf", MediaType.extensionOf("/tmp/report.v2.Pdf"));
        Assert.assertEquals("gz", MediaType.extensionOf("archive.tar.gz"));
        Assert.assertNull(MediaType.extensionOf("no-extension"));
        Assert.assertNull(MediaType.extensionOf("trailing."));
        Assert.assertNull(MediaType.extensionOf(null));
        Assert.assertNull(MediaType.extensionOf(""));
    }

    @Test
    public void testWhitelistResolve() {
        Assert.assertEquals(MediaType.IMAGE, MediaType.resolveByFileName("a.jpeg"));
        Assert.assertEquals(MediaType.IMAGE, MediaType.resolveByFileName("b.WEBP"));
        Assert.assertEquals(MediaType.PDF, MediaType.resolveByFileName("c.pdf"));
        Assert.assertEquals(MediaType.VIDEO, MediaType.resolveByFileName("d.mp4"));

        // 可执行脚本、动态页面与矢量图均不在白名单内
        Assert.assertNull(MediaType.resolveByFileName("shell.jsp"));
        Assert.assertNull(MediaType.resolveByFileName("virus.exe"));
        Assert.assertNull(MediaType.resolveByFileName("logo.svg"));
        Assert.assertNull(MediaType.resolveByFileName("payload.sh"));
        Assert.assertNull(MediaType.resolveByFileName("fake.png.jsp"));
    }

    @Test
    public void testSizeLimitPerType() {
        Assert.assertEquals(10L * 1024 * 1024, MediaType.IMAGE.getMaxSize());
        Assert.assertEquals(20L * 1024 * 1024, MediaType.PDF.getMaxSize());
        Assert.assertEquals(100L * 1024 * 1024, MediaType.VIDEO.getMaxSize());

        Assert.assertEquals("10MB", MediaType.IMAGE.getMaxSizeText());
        Assert.assertEquals("100MB", MediaType.VIDEO.getMaxSizeText());

        String allowList = MediaType.allowListText();
        Assert.assertTrue(allowList.contains("jpg/jpeg/png/gif/webp"));
        Assert.assertTrue(allowList.contains("pdf"));
        Assert.assertTrue(allowList.contains("mp4"));
    }

    @Test
    public void testImageFlag() {
        Assert.assertTrue(MediaType.IMAGE.isImage());
        Assert.assertFalse(MediaType.PDF.isImage());
        Assert.assertFalse(MediaType.VIDEO.isImage());
    }

    @Test
    public void testSiteConfigWhitelist() {
        Assert.assertTrue(PortalConstants.isSiteConfigKey("site_name"));
        Assert.assertTrue(PortalConstants.isSiteConfigKey("site_logo"));
        Assert.assertFalse(PortalConstants.isSiteConfigKey("site_hack"));
        Assert.assertFalse(PortalConstants.isSiteConfigKey(null));

        Assert.assertEquals("站点名称", PortalConstants.siteConfigLabel("site_name"));
        Assert.assertEquals(1, PortalConstants.siteConfigSortOrder("site_name"));
    }

    @Test
    public void testSortNormalization() {
        Assert.assertEquals(PortalConstants.SORT_HOT, PortalConstants.normalizeSort("HOT"));
        Assert.assertEquals(PortalConstants.SORT_TOP, PortalConstants.normalizeSort("top"));
        Assert.assertEquals(PortalConstants.SORT_LATEST, PortalConstants.normalizeSort("unknown"));
        Assert.assertEquals(PortalConstants.SORT_LATEST, PortalConstants.normalizeSort(null));
    }
}
