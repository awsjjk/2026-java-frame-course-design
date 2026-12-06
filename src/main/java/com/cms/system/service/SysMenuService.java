package com.cms.system.service;

import com.cms.system.dto.MenuSaveDTO;
import com.cms.system.entity.SysMenu;

import java.util.List;

/**
 * 菜单权限管理业务接口
 */
public interface SysMenuService {

    /**
     * 一次查询全量菜单并在内存中以 O(N) 组装完整菜单权限树（消除递归 N+1）
     */
    List<SysMenu> listMenuTree();

    /**
     * 查询平铺菜单列表（按排序号升序）
     */
    List<SysMenu> listAllMenus();

    /**
     * 将平铺菜单列表在内存中组装为树形结构（O(N) 算法）
     */
    List<SysMenu> buildMenuTree(List<SysMenu> flatMenus);

    /**
     * 查询单个菜单详情
     */
    SysMenu getById(Long id);

    /**
     * 新增菜单/目录/按钮权限
     */
    Long createMenu(MenuSaveDTO dto);

    /**
     * 编辑菜单（校验不可将父节点设为自身或子孙节点）
     */
    void updateMenu(Long id, MenuSaveDTO dto);

    /**
     * 删除菜单（存在子节点时拒绝删除）
     */
    void deleteMenu(Long id);
}
