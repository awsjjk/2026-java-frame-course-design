package com.cms.common;

import com.cms.common.constant.CommonConstants;
import com.cms.common.util.DfaFilterUtil;
import com.cms.common.util.Md5Util;
import com.cms.common.util.OrderByUtil;
import com.cms.common.util.PasswordUtil;
import com.cms.common.util.XssUtil;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

/**
 * 公共模块核心工具类单元测试
 */
public class CommonUtilsTest {

    @Test
    public void testPasswordEncodeAndMatch() {
        String encoded = PasswordUtil.encode("123456");
        Assert.assertNotNull(encoded);
        Assert.assertTrue(PasswordUtil.matches("123456", encoded));
        Assert.assertFalse(PasswordUtil.matches("wrong", encoded));
        System.out.println("Generated BCrypt for 123456: " + encoded);
    }

    @Test
    public void testDfaFilterReplaceAndBlock() {
        DfaFilterUtil dfa = new DfaFilterUtil();
        dfa.reload(Arrays.asList(
                new DfaFilterUtil.WordRule("垃圾广告", "***", CommonConstants.SENSITIVE_STRATEGY_REPLACE),
                new DfaFilterUtil.WordRule("违禁词测试", "***", CommonConstants.SENSITIVE_STRATEGY_BLOCK)
        ));

        DfaFilterUtil.FilterResult r1 = dfa.filter("这是一条垃圾广告评论");
        Assert.assertFalse(r1.isBlocked());
        Assert.assertEquals("这是一条***评论", r1.getFilteredText());
        Assert.assertTrue(r1.getHitWords().contains("垃圾广告"));

        DfaFilterUtil.FilterResult r2 = dfa.filter("包含违禁词测试的内容");
        Assert.assertTrue(r2.isBlocked());
        Assert.assertTrue(r2.getHitWords().contains("违禁词测试"));
    }

    @Test
    public void testXssClean() {
        String dirty = "<p>正常正文</p><script>alert('xss')</script><img src='/uploads/a.png' onerror='alert(1)'>";
        String cleaned = XssUtil.cleanRichHtml(dirty);
        Assert.assertFalse(cleaned.contains("<script>"));
        Assert.assertFalse(cleaned.contains("onerror"));
        Assert.assertTrue(cleaned.contains("正常正文"));
    }

    @Test
    public void testMd5AndOrderBy() {
        Assert.assertEquals("e10adc3949ba59abbe56e057f20f883e", Md5Util.md5Hex("123456"));

        Map<String, String> allowed = Collections.singletonMap("viewCount", "a.view_count");
        Assert.assertEquals("a.view_count DESC", OrderByUtil.buildSafeOrderBy("viewCount", "desc", allowed, "a.id DESC"));
        Assert.assertEquals("a.id DESC", OrderByUtil.buildSafeOrderBy("id; DROP TABLE cms_article;--", "desc", allowed, "a.id DESC"));
    }
}
