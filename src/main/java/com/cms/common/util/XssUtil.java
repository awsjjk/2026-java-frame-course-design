package com.cms.common.util;

import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;

/**
 * 基于 Jsoup 的 XSS 富文本与纯文本过滤工具类
 * 文章正文入库前调用 cleanRichHtml，普通文本字段调用 stripHtml
 */
public final class XssUtil {

    private static final Safelist RICH_TEXT_SAFELIST = Safelist.relaxed()
            .addTags("section", "hr", "figure", "figcaption", "pre", "code")
            .addAttributes(":all", "class", "style")
            .addAttributes("img", "src", "alt", "title", "width", "height")
            .addAttributes("a", "href", "title", "target", "rel")
            .addProtocols("img", "src", "http", "https", "data")
            .preserveRelativeLinks(true);

    private XssUtil() {
    }

    /**
     * 清洗富文本 HTML：保留安全的排版标签与图片，剔除 script、iframe、onerror 等危险内容
     */
    public static String cleanRichHtml(String html) {
        if (html == null || html.isEmpty()) {
            return html;
        }
        return Jsoup.clean(html, "http://localhost", RICH_TEXT_SAFELIST);
    }

    /**
     * 清除所有 HTML 标签，仅保留纯文本（适用于摘要、评论、昵称等）
     */
    public static String stripHtml(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        return Jsoup.clean(text, Safelist.none());
    }
}
