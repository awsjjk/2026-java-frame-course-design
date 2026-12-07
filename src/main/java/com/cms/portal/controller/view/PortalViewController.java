package com.cms.portal.controller.view;

import com.cms.common.result.PageResult;
import com.cms.portal.constant.PortalConstants;
import com.cms.portal.service.CmsSiteConfigService;
import com.cms.portal.service.PortalQueryService;
import com.cms.portal.vo.PortalArticleDetailVO;
import com.cms.portal.vo.PortalArticleVO;
import com.cms.portal.vo.PortalCategoryVO;
import com.cms.portal.vo.PortalHomeVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.http.HttpServletRequest;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 企业门户前台原生 JSP 页面路由控制器。
 * <p>
 * 门户采用服务端渲染：控制器聚合数据后转发至 /WEB-INF/views/portal/*.jsp，
 * 页面内仅使用 JSTL + EL 输出，杜绝 &lt;% %&gt; 脚本片段。
 */
@Controller
public class PortalViewController {

    @Autowired
    private PortalQueryService portalQueryService;

    @Autowired
    private CmsSiteConfigService cmsSiteConfigService;

    /**
     * 门户首页：轮播图、公告条、导航分类、置顶推荐、最新动态、热门排行
     */
    @GetMapping({"/", "/portal"})
    public String index(Model model) {
        PortalHomeVO home = portalQueryService.loadHome();
        model.addAttribute("siteConfig", home.getSiteConfig());
        model.addAttribute("navCategories", home.getNavCategories());
        model.addAttribute("banners", home.getBanners());
        model.addAttribute("notices", home.getNotices());
        model.addAttribute("featuredArticles", home.getFeaturedArticles());
        model.addAttribute("latestArticles", home.getLatestArticles());
        model.addAttribute("hotArticles", home.getHotArticles());
        model.addAttribute("publishedCount", home.getPublishedCount());
        model.addAttribute("currentCategoryId", null);
        model.addAttribute("pageTitle", "首页");
        return "portal/index";
    }

    /**
     * 分类列表页：面包屑 + 子分类筛选 + 最新/最热排序 + 分页
     */
    @GetMapping("/portal/category/{id}")
    public String category(@PathVariable("id") Long id,
                           @RequestParam(value = "sort", defaultValue = PortalConstants.SORT_LATEST) String sort,
                           @RequestParam(value = "pageNum", defaultValue = "1") long pageNum,
                           Model model,
                           HttpServletRequest request) {
        PortalCategoryVO category = portalQueryService.getCategory(id);
        List<PortalCategoryVO> breadcrumb = portalQueryService.getBreadcrumb(id);
        String normalizedSort = PortalConstants.normalizeSort(sort);
        PageResult<PortalArticleVO> pageResult = portalQueryService.pageArticles(
                id, null, normalizedSort, pageNum, PortalConstants.DEFAULT_PAGE_SIZE);

        fillPortalShell(model, category.getId());
        model.addAttribute("pageTitle", category.getName());
        model.addAttribute("currentCategory", category);
        model.addAttribute("subCategories", category.getChildren());
        model.addAttribute("breadcrumb", breadcrumb);
        model.addAttribute("pageResult", pageResult);
        model.addAttribute("sort", normalizedSort);
        model.addAttribute("keyword", "");
        model.addAttribute("pageBaseUrl", request.getContextPath() + "/portal/category/" + id
                + "?sort=" + normalizedSort + "&");
        return "portal/list";
    }

    /**
     * 全站检索页：关键词模糊检索 + 可选分类 + 排序 + 分页
     */
    @GetMapping("/portal/search")
    public String search(@RequestParam(value = "keyword", required = false) String keyword,
                         @RequestParam(value = "categoryId", required = false) Long categoryId,
                         @RequestParam(value = "sort", defaultValue = PortalConstants.SORT_LATEST) String sort,
                         @RequestParam(value = "pageNum", defaultValue = "1") long pageNum,
                         Model model,
                         HttpServletRequest request) {
        String normalizedSort = PortalConstants.normalizeSort(sort);
        String safeKeyword = keyword == null ? "" : keyword.trim();

        PageResult<PortalArticleVO> pageResult = portalQueryService.pageArticles(
                categoryId, safeKeyword, normalizedSort, pageNum, PortalConstants.DEFAULT_PAGE_SIZE);

        fillPortalShell(model, categoryId);
        model.addAttribute("pageTitle", safeKeyword.isEmpty() ? "全站检索" : "检索：" + safeKeyword);
        model.addAttribute("currentCategory", categoryId == null ? null : portalQueryService.getCategory(categoryId));
        model.addAttribute("subCategories", null);
        model.addAttribute("breadcrumb", null);
        model.addAttribute("pageResult", pageResult);
        model.addAttribute("sort", normalizedSort);
        model.addAttribute("keyword", safeKeyword);
        model.addAttribute("pageBaseUrl", buildSearchBaseUrl(request, safeKeyword, categoryId, normalizedSort));
        return "portal/list";
    }

    /**
     * 文章详情页：校验已发布状态、原子递增浏览量并展示上下篇导航
     */
    @GetMapping("/portal/article/{id}")
    public String article(@PathVariable("id") Long id, Model model) {
        PortalArticleDetailVO article = portalQueryService.getArticleDetail(id, true);
        fillPortalShell(model, article.getCategoryId());
        model.addAttribute("pageTitle", article.getTitle());
        model.addAttribute("article", article);
        return "portal/detail";
    }

    /**
     * 填充门户公共外壳数据（顶部导航、站点信息、当前分类高亮）
     */
    private void fillPortalShell(Model model, Long currentCategoryId) {
        model.addAttribute("siteConfig", cmsSiteConfigService.getSiteConfigMap());
        model.addAttribute("navCategories", portalQueryService.listCategoryTree());
        model.addAttribute("currentCategoryId", currentCategoryId);
    }

    /**
     * 构造检索页分页基础 URL（保留关键词、分类与排序条件）
     */
    private String buildSearchBaseUrl(HttpServletRequest request, String keyword, Long categoryId, String sort) {
        StringBuilder url = new StringBuilder(request.getContextPath())
                .append("/portal/search?keyword=")
                .append(urlEncode(keyword));
        if (categoryId != null) {
            url.append("&categoryId=").append(categoryId);
        }
        url.append("&sort=").append(sort).append("&");
        return url.toString();
    }

    private String urlEncode(String value) {
        try {
            return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8.name());
        } catch (UnsupportedEncodingException e) {
            return "";
        }
    }
}
