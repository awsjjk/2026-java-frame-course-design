package com.cms.system.controller.api;

import com.cms.common.annotation.Log;
import com.cms.common.annotation.RequiresPerm;
import com.cms.common.constant.Logical;
import com.cms.common.result.PageResult;
import com.cms.common.result.Result;
import com.cms.system.dto.RoleMenuAssignDTO;
import com.cms.system.dto.RoleSaveDTO;
import com.cms.system.entity.SysRole;
import com.cms.system.service.SysRoleService;
import com.cms.system.vo.RoleVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 系统角色管理 RESTful API 控制器
 */
@RestController
@RequestMapping("/api/admin/roles")
public class SysRoleApiController {

    @Autowired
    private SysRoleService sysRoleService;

    @GetMapping
    @RequiresPerm("sys:role:list")
    public Result<PageResult<RoleVO>> pageRoles(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String roleName,
            @RequestParam(required = false) String roleKey) {
        return Result.ok(sysRoleService.pageRoles(pageNum, pageSize, roleName, roleKey));
    }

    @GetMapping("/all")
    @RequiresPerm(value = {"sys:role:list", "sys:user:list"}, logical = Logical.OR)
    public Result<List<SysRole>> listAllRoles() {
        return Result.ok(sysRoleService.listAllRoles());
    }

    @GetMapping("/{id}")
    @RequiresPerm("sys:role:list")
    public Result<RoleVO> getRole(@PathVariable Long id) {
        return Result.ok(sysRoleService.getRoleDetail(id));
    }

    @PostMapping
    @RequiresPerm("sys:role:manage")
    @Log(module = "角色管理", action = "新增角色")
    public Result<Map<String, Long>> createRole(@Valid @RequestBody RoleSaveDTO dto) {
        Long id = sysRoleService.createRole(dto);
        return Result.ok("角色创建成功", Collections.singletonMap("id", id));
    }

    @PutMapping("/{id}")
    @RequiresPerm("sys:role:manage")
    @Log(module = "角色管理", action = "编辑角色")
    public Result<Void> updateRole(@PathVariable Long id, @Valid @RequestBody RoleSaveDTO dto) {
        sysRoleService.updateRole(id, dto);
        return Result.ok("角色信息已更新", null);
    }

    @PutMapping("/{id}/menus")
    @RequiresPerm("sys:role:manage")
    @Log(module = "角色管理", action = "分配菜单权限")
    public Result<Void> assignMenus(@PathVariable Long id, @Valid @RequestBody RoleMenuAssignDTO dto) {
        sysRoleService.assignMenus(id, dto.getMenuIds());
        return Result.ok("菜单权限已更新", null);
    }

    @DeleteMapping("/{id}")
    @RequiresPerm("sys:role:manage")
    @Log(module = "角色管理", action = "删除角色")
    public Result<Void> deleteRole(@PathVariable Long id) {
        sysRoleService.deleteRole(id);
        return Result.ok("角色已删除", null);
    }
}
