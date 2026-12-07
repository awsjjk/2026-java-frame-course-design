package com.cms.portal.controller.view;

import com.cms.common.annotation.RequiresPerm;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * 后台“门户与媒资”原生 JSP 页面路由控制器（模块三）。
 * <p>
 * 页面本身只负责布局与原生 fetch 调用，数据全部由 /api/admin/** 接口提供，
 * 因此页面路由仅需做权限校验与菜单高亮。
 */
@Controller
@RequestMapping("/admin/cms")
public class PortalAdminViewController {

    /**
     * 统一媒资素材库
     */
    @GetMapping("/media")
    @RequiresPerm("cms:media:list")
    public String mediaListPage(Model model) {
        model.addAttribute("activeMenu", "/admin/cms/media");
        model.addAttribute("pageTitle", "媒资素材库");
        return "admin/cms/media-list";
    }

    /**
     * 选图弹窗（由文章编辑页、站点配置页、轮播图管理页通过 window.open 打开）
     */
    @GetMapping("/media/picker")
    @RequiresPerm("cms:media:list")
    public String mediaPickerPage(Model model) {
        model.addAttribute("pageTitle", "从媒资库选择图片");
        return "admin/cms/media-picker";
    }

    /**
     * 站点配置
     */
    @GetMapping("/site-config")
    @RequiresPerm("cms:site:config")
    public String siteConfigPage(Model model) {
        model.addAttribute("activeMenu", "/admin/cms/site-config");
        model.addAttribute("pageTitle", "站点配置");
        return "admin/cms/site-config";
    }

    /**
     * 轮播图与公告管理
     */
    @GetMapping("/banners")
    @RequiresPerm("cms:site:banner")
    public String bannerListPage(Model model) {
        model.addAttribute("activeMenu", "/admin/cms/banners");
        model.addAttribute("pageTitle", "轮播与公告");
        return "admin/cms/banner-list";
    }
}
