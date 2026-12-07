package com.cms.interact.controller;

import com.cms.common.annotation.RequiresPerm;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class InteractViewController {
  @GetMapping("/admin/cms/comments")
  @RequiresPerm("cms:comment:list")
  public String comments(Model model) {
    return page(model, "评论管理", "/admin/cms/comments", "comments");
  }

  @GetMapping("/admin/cms/sensitive")
  @RequiresPerm("cms:sensitive:list")
  public String sensitive(Model model) {
    return page(model, "敏感词库", "/admin/cms/sensitive", "sensitive");
  }

  @GetMapping("/admin/cms/recycle")
  @RequiresPerm("cms:recycle:list")
  public String recycle(Model model) {
    return page(model, "内容回收站", "/admin/cms/recycle", "recycle");
  }

  @GetMapping("/admin/interact/dashboard")
  @RequiresPerm("cms:dashboard:view")
  public String dashboard(Model model) {
    return page(model, "内容数据看板", "/admin/dashboard", "dashboard");
  }

  @GetMapping("/portal/comments")
  public String portalComments() {
    return "interact/portal-comments";
  }

  private String page(Model model, String title, String activeMenu, String screen) {
    model.addAttribute("pageTitle", title);
    model.addAttribute("activeMenu", activeMenu);
    model.addAttribute("interactScreen", screen);
    return "interact/workspace";
  }
}
