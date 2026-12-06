package com.cms.system.service;

import com.cms.common.result.PageResult;
import com.cms.system.dto.RoleSaveDTO;
import com.cms.system.entity.SysRole;
import com.cms.system.vo.RoleVO;

import java.util.List;

/**
 * 系统角色管理业务接口
 */
public interface SysRoleService {

    /**
     * 分页查询角色列表（批量统计绑定用户数，消除 N+1）
     */
    PageResult<RoleVO> pageRoles(int pageNum, int pageSize, String roleName, String roleKey);

    /**
     * 查询全部角色列表（供用户管理下拉/复选框分配角色使用）
     */
    List<SysRole> listAllRoles();

    /**
     * 查询角色详情（含已勾选的菜单 ID 列表）
     */
    RoleVO getRoleDetail(Long id);

    /**
     * 新增角色并可选分配菜单权限
     */
    Long createRole(RoleSaveDTO dto);

    /**
     * 编辑角色信息并可选更新菜单权限
     */
    void updateRole(Long id, RoleSaveDTO dto);

    /**
     * 事务更新角色的菜单与按钮权限
     */
    void assignMenus(Long roleId, List<Long> menuIds);

    /**
     * 删除角色（删除前校验是否仍绑定用户）
     */
    void deleteRole(Long id);
}
