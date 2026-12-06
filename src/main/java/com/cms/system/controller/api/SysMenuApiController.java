package com.cms.system.controller.api;

import com.cms.common.annotation.Log;
import com.cms.common.annotation.RequiresPerm;
import com.cms.common.constant.Logical;
import com.cms.common.result.Result;
import com.cms.system.dto.MenuSaveDTO;
import com.cms.system.entity.SysMenu;
import com.cms.system.service.SysMenuService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 菜单权限树管理 RESTful API 控制器
 */
@RestController
@RequestMapping("/api/admin/menus")
public class SysMenuApiController {

    @Autowired
    private SysMenuService sysMenuService;

    @GetMapping("/tree")
    @RequiresPerm(value = {"sys:menu:list", "sys:role:list"}, logical = Logical.OR)
    public Result<List<SysMenu>> listMenuTree() {
        return Result.ok(sysMenuService.listMenuTree());
    }

    @GetMapping
    @RequiresPerm("sys:menu:list")
    public Result<List<SysMenu>> listAllMenus() {
        return Result.ok(sysMenuService.listAllMenus());
    }

    @GetMapping("/{id}")
    @RequiresPerm("sys:menu:list")
    public Result<SysMenu> getMenu(@PathVariable Long id) {
        return Result.ok(sysMenuService.getById(id));
    }

    @PostMapping
    @RequiresPerm("sys:menu:manage")
    @Log(module = "菜单权限", action = "新增菜单")
    public Result<Map<String, Long>> createMenu(@Valid @RequestBody MenuSaveDTO dto) {
        Long id = sysMenuService.createMenu(dto);
        return Result.ok("菜单权限创建成功", Collections.singletonMap("id", id));
    }

    @PutMapping("/{id}")
    @RequiresPerm("sys:menu:manage")
    @Log(module = "菜单权限", action = "编辑菜单")
    public Result<Void> updateMenu(@PathVariable Long id, @Valid @RequestBody MenuSaveDTO dto) {
        sysMenuService.updateMenu(id, dto);
        return Result.ok("菜单权限已更新", null);
    }

    @DeleteMapping("/{id}")
    @RequiresPerm("sys:menu:manage")
    @Log(module = "菜单权限", action = "删除菜单")
    public Result<Void> deleteMenu(@PathVariable Long id) {
        sysMenuService.deleteMenu(id);
        return Result.ok("菜单权限已删除", null);
    }
}
