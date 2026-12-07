package com.cms.content.controller.view;

import com.cms.common.annotation.RequiresPerm;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 后台「内容采编」原生 JSP 页面路由控制器（模块二）。
 * <p>
 * 页面只负责布局与原生 fetch 调用，数据全部由 /api/admin/** 接口提供，
 * 因此页面路由仅需做权限校验与菜单高亮。
 */
@Controller
@RequestMapping("/admin/cms")
public class ContentAdminViewController {

    /**
     * 内容分类管理（无限级树表格）
     */
    @GetMapping("/categories")
    @RequiresPerm("cms:category:list")
    public String categoryListPage(Model model) {
        model.addAttribute("activeMenu", "/admin/cms/categories");
        model.addAttribute("pageTitle", "内容分类");
        return "admin/cms/category-list";
    }

    /**
     * 文章采编列表（多条件检索 + 批量操作）
     */
    @GetMapping("/articles")
    @RequiresPerm("cms:article:list")
    public String articleListPage(Model model) {
        model.addAttribute("activeMenu", "/admin/cms/articles");
        model.addAttribute("pageTitle", "文章管理");
        return "admin/cms/article-list";
    }

    /**
     * 文章新建 / 编辑
     *
     * @param id 为空表示新建
     */
    @GetMapping("/articles/edit")
    @RequiresPerm("cms:article:list")
    public String articleEditPage(@RequestParam(value = "id", required = false) Long id, Model model) {
        model.addAttribute("activeMenu", "/admin/cms/articles");
        model.addAttribute("pageTitle", id == null ? "新建文章" : "编辑文章");
        model.addAttribute("articleId", id);
        return "admin/cms/article-edit";
    }

    /**
     * 文章历史版本
     */
    @GetMapping("/articles/history")
    @RequiresPerm("cms:article:list")
    public String articleHistoryPage(@RequestParam("articleId") Long articleId, Model model) {
        model.addAttribute("activeMenu", "/admin/cms/articles");
        model.addAttribute("pageTitle", "历史版本");
        model.addAttribute("articleId", articleId);
        return "admin/cms/article-history";
    }

    /**
     * 审核台：待审核文章列表
     */
    @GetMapping("/audits")
    @RequiresPerm("cms:article:audit")
    public String auditListPage(Model model) {
        model.addAttribute("activeMenu", "/admin/cms/audits");
        model.addAttribute("pageTitle", "内容审核");
        return "admin/cms/audit-list";
    }

    /**
     * 审核台：单篇文章审核详情
     */
    @GetMapping("/audits/{articleId}")
    @RequiresPerm("cms:article:audit")
    public String auditDetailPage(@org.springframework.web.bind.annotation.PathVariable("articleId") Long articleId,
                                  Model model) {
        model.addAttribute("activeMenu", "/admin/cms/audits");
        model.addAttribute("pageTitle", "审核详情");
        model.addAttribute("articleId", articleId);
        return "admin/cms/audit-detail";
    }
}
