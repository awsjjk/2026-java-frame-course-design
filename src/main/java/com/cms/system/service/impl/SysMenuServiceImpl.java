package com.cms.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cms.common.constant.ResultCode;
import com.cms.common.exception.BusinessException;
import com.cms.system.dto.MenuSaveDTO;
import com.cms.system.entity.SysMenu;
import com.cms.system.entity.SysRoleMenu;
import com.cms.system.mapper.SysMenuMapper;
import com.cms.system.mapper.SysRoleMenuMapper;
import com.cms.system.service.SysMenuService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 菜单权限管理业务实现
 * 一次性查询全量菜单并在内存中以 O(N) 组装树结构，彻底消除递归查库 N+1 问题。
 */
@Service
public class SysMenuServiceImpl implements SysMenuService {

    @Autowired
    private SysMenuMapper sysMenuMapper;

    @Autowired
    private SysRoleMenuMapper sysRoleMenuMapper;

    @Override
    public List<SysMenu> listMenuTree() {
        List<SysMenu> allMenus = listAllMenus();
        return buildMenuTree(allMenus);
    }

    @Override
    public List<SysMenu> listAllMenus() {
        return sysMenuMapper.selectList(
                new LambdaQueryWrapper<SysMenu>()
                        .orderByAsc(SysMenu::getSortOrder)
                        .orderByAsc(SysMenu::getId)
        );
    }

    @Override
    public List<SysMenu> buildMenuTree(List<SysMenu> flatMenus) {
        if (flatMenus == null || flatMenus.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, SysMenu> nodeMap = new LinkedHashMap<>(flatMenus.size());
        for (SysMenu item : flatMenus) {
            SysMenu copy = copyMenuShallow(item);
            nodeMap.put(copy.getId(), copy);
        }

        List<SysMenu> roots = new ArrayList<>();
        for (SysMenu node : nodeMap.values()) {
            Long parentId = node.getParentId();
            if (parentId == null || parentId == 0L || !nodeMap.containsKey(parentId)) {
                roots.add(node);
            } else {
                nodeMap.get(parentId).getChildren().add(node);
            }
        }
        return roots;
    }

    @Override
    public SysMenu getById(Long id) {
        SysMenu menu = sysMenuMapper.selectById(id);
        if (menu == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "菜单权限不存在");
        }
        return menu;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createMenu(MenuSaveDTO dto) {
        Long parentId = dto.getParentId() == null ? 0L : dto.getParentId();
        if (parentId != 0L && sysMenuMapper.selectById(parentId) == null) {
            throw new BusinessException("所选父级菜单不存在");
        }

        SysMenu menu = new SysMenu();
        menu.setParentId(parentId);
        menu.setMenuName(dto.getMenuName().trim());
        menu.setMenuType(dto.getMenuType().trim());
        menu.setPath(StringUtils.hasText(dto.getPath()) ? dto.getPath().trim() : null);
        menu.setPerms(StringUtils.hasText(dto.getPerms()) ? dto.getPerms().trim() : null);
        menu.setSortOrder(dto.getSortOrder() == null ? 0 : dto.getSortOrder());
        menu.setIsVisible(dto.getIsVisible() == null ? 1 : dto.getIsVisible());
        sysMenuMapper.insert(menu);
        return menu.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMenu(Long id, MenuSaveDTO dto) {
        SysMenu existing = getById(id);
        Long parentId = dto.getParentId() == null ? 0L : dto.getParentId();
        if (id.equals(parentId)) {
            throw new BusinessException("父级菜单不能设置为自身");
        }
        if (parentId != 0L) {
            // 单次查全表在内存检测是否将父级设为子孙节点（防止成环，无递归查库）
            List<SysMenu> allMenus = listAllMenus();
            Map<Long, Long> parentMap = new HashMap<>(allMenus.size());
            for (SysMenu m : allMenus) {
                parentMap.put(m.getId(), m.getParentId());
            }
            if (!parentMap.containsKey(parentId)) {
                throw new BusinessException("所选父级菜单不存在");
            }
            Set<Long> visited = new HashSet<>();
            Long cursor = parentId;
            while (cursor != null && cursor != 0L && visited.add(cursor)) {
                if (id.equals(cursor)) {
                    throw new BusinessException("父级菜单不能设置为当前菜单的子孙节点");
                }
                cursor = parentMap.get(cursor);
            }
        }

        existing.setParentId(parentId);
        existing.setMenuName(dto.getMenuName().trim());
        existing.setMenuType(dto.getMenuType().trim());
        existing.setPath(StringUtils.hasText(dto.getPath()) ? dto.getPath().trim() : null);
        existing.setPerms(StringUtils.hasText(dto.getPerms()) ? dto.getPerms().trim() : null);
        existing.setSortOrder(dto.getSortOrder() == null ? 0 : dto.getSortOrder());
        existing.setIsVisible(dto.getIsVisible() == null ? 1 : dto.getIsVisible());
        sysMenuMapper.updateById(existing);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMenu(Long id) {
        getById(id);
        Long childCount = sysMenuMapper.selectCount(
                new LambdaQueryWrapper<SysMenu>().eq(SysMenu::getParentId, id)
        );
        if (childCount != null && childCount > 0) {
            throw new BusinessException("该菜单下存在子菜单或按钮权限，请先删除子节点");
        }
        sysRoleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getMenuId, id));
        sysMenuMapper.deleteById(id);
    }

    private SysMenu copyMenuShallow(SysMenu src) {
        SysMenu copy = new SysMenu();
        copy.setId(src.getId());
        copy.setParentId(src.getParentId());
        copy.setMenuName(src.getMenuName());
        copy.setMenuType(src.getMenuType());
        copy.setPath(src.getPath());
        copy.setPerms(src.getPerms());
        copy.setSortOrder(src.getSortOrder());
        copy.setIsVisible(src.getIsVisible());
        copy.setChildren(new ArrayList<>());
        return copy;
    }
}
