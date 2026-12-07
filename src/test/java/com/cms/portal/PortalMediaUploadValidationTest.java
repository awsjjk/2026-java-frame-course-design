package com.cms.portal;

import com.cms.common.exception.BusinessException;
import com.cms.portal.service.impl.CmsMediaServiceImpl;
import org.junit.Assert;
import org.junit.Test;
import org.springframework.mock.web.MockMultipartFile;

/**
 * 媒资上传入参校验单元测试。
 * <p>
 * 上传链路的“空文件、后缀白名单、类型大小上限”三类校验全部发生在落库与落盘之前，
 * 因此无需数据库即可验证，是模块三安全性的第一道防线。
 */
public class PortalMediaUploadValidationTest {

    private final CmsMediaServiceImpl mediaService = new CmsMediaServiceImpl();

    @Test
    public void testRejectEmptyFile() {
        MockMultipartFile empty = new MockMultipartFile("file", "photo.png", "image/png", new byte[0]);
        BusinessException ex = Assert.assertThrows(BusinessException.class,
                () -> mediaService.upload(empty, null));
        Assert.assertTrue(ex.getMessage().contains("请选择需要上传的文件"));
    }

    @Test
    public void testRejectNullFile() {
        BusinessException ex = Assert.assertThrows(BusinessException.class,
                () -> mediaService.upload(null, null));
        Assert.assertTrue(ex.getMessage().contains("请选择需要上传的文件"));
    }

    @Test
    public void testRejectScriptAndExecutableFiles() {
        String[] illegalNames = {"shell.jsp", "payload.jspx", "virus.exe", "run.sh", "logo.svg", "no-extension"};
        for (String name : illegalNames) {
            MockMultipartFile file = new MockMultipartFile("file", name, "application/octet-stream",
                    "test".getBytes());
            BusinessException ex = Assert.assertThrows("应拒绝非法后缀: " + name, BusinessException.class,
                    () -> mediaService.upload(file, null));
            Assert.assertTrue("提示应包含白名单说明: " + ex.getMessage(),
                    ex.getMessage().contains("不支持的文件类型"));
        }
    }

    @Test
    public void testRejectPathTraversalFileName() {
        MockMultipartFile file = new MockMultipartFile("file", "..\\..\\webapps\\shell.jsp",
                "application/octet-stream", "test".getBytes());
        BusinessException ex = Assert.assertThrows(BusinessException.class,
                () -> mediaService.upload(file, null));
        Assert.assertTrue(ex.getMessage().contains("不支持的文件类型"));
    }

    @Test
    public void testRejectOversizeImage() {
        byte[] content = new byte[10 * 1024 * 1024 + 1];
        MockMultipartFile file = new MockMultipartFile("file", "big.png", "image/png", content);
        BusinessException ex = Assert.assertThrows(BusinessException.class,
                () -> mediaService.upload(file, null));
        Assert.assertTrue(ex.getMessage().contains("超出限制"));
        Assert.assertTrue(ex.getMessage().contains("10MB"));
    }
}
