package com.cms.system.controller.view;

import com.cms.common.annotation.RequiresPerm;
import com.cms.common.util.SessionUtil;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import javax.servlet.http.HttpServletRequest;

/**
 * 后台管理原生 JSP 页面路由控制器（模块一：登录/注册/后台首页/系统安全管理）
 */
@Controller
@RequestMapping("/admin")
public class AdminViewController {

    @GetMapping("/login")
    public String loginPage(HttpServletRequest request) {
        if (SessionUtil.getLoginUser(request) != null) {
            return "redirect:/admin/dashboard";
        }
        return "admin/login";
    }

    @GetMapping("/register")
    public String registerPage(HttpServletRequest request) {
        if (SessionUtil.getLoginUser(request) != null) {
            return "redirect:/admin/dashboard";
        }
        return "admin/register";
    }

    @GetMapping({"", "/", "/dashboard"})
    public String dashboardPage(Model model) {
        model.addAttribute("activeMenu", "/admin/dashboard");
        model.addAttribute("pageTitle", "内容数据看板");
        model.addAttribute("interactScreen", "dashboard");
        return "interact/workspace";
    }

    @GetMapping("/sys/users")
    @RequiresPerm("sys:user:list")
    public String userListPage(Model model) {
        model.addAttribute("activeMenu", "/admin/sys/users");
        model.addAttribute("pageTitle", "用户管理");
        return "admin/sys/user-list";
    }

    @GetMapping("/sys/roles")
    @RequiresPerm("sys:role:list")
    public String roleListPage(Model model) {
        model.addAttribute("activeMenu", "/admin/sys/roles");
        model.addAttribute("pageTitle", "角色管理");
        return "admin/sys/role-list";
    }

    @GetMapping("/sys/menus")
    @RequiresPerm("sys:menu:list")
    public String menuListPage(Model model) {
        model.addAttribute("activeMenu", "/admin/sys/menus");
        model.addAttribute("pageTitle", "菜单权限管理");
        return "admin/sys/menu-list";
    }

    @GetMapping("/sys/operlogs")
    @RequiresPerm("sys:log:list")
    public String operLogListPage(Model model) {
        model.addAttribute("activeMenu", "/admin/sys/operlogs");
        model.addAttribute("pageTitle", "操作审计日志");
        return "admin/sys/operlog-list";
    }
}
