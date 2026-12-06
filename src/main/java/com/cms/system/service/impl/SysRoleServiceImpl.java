package com.cms.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cms.common.constant.CommonConstants;
import com.cms.common.constant.ResultCode;
import com.cms.common.exception.BusinessException;
import com.cms.common.result.PageResult;
import com.cms.system.dto.RoleSaveDTO;
import com.cms.system.entity.SysRole;
import com.cms.system.entity.SysRoleMenu;
import com.cms.system.entity.SysUserRole;
import com.cms.system.mapper.SysMenuMapper;
import com.cms.system.mapper.SysRoleMapper;
import com.cms.system.mapper.SysRoleMenuMapper;
import com.cms.system.mapper.SysUserRoleMapper;
import com.cms.system.service.SysRoleService;
import com.cms.system.vo.RoleUserCountVO;
import com.cms.system.vo.RoleVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 系统角色管理业务实现
 */
@Service
public class SysRoleServiceImpl implements SysRoleService {

    @Autowired
    private SysRoleMapper sysRoleMapper;

    @Autowired
    private SysRoleMenuMapper sysRoleMenuMapper;

    @Autowired
    private SysUserRoleMapper sysUserRoleMapper;

    @Autowired
    private SysMenuMapper sysMenuMapper;

    @Override
    public PageResult<RoleVO> pageRoles(int pageNum, int pageSize, String roleName, String roleKey) {
        Page<SysRole> page = new Page<>(Math.max(1, pageNum), Math.min(100, Math.max(1, pageSize)));
        LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(roleName)) {
            wrapper.like(SysRole::getRoleName, roleName.trim());
        }
        if (StringUtils.hasText(roleKey)) {
            wrapper.like(SysRole::getRoleKey, roleKey.trim());
        }
        wrapper.orderByAsc(SysRole::getId);

        Page<SysRole> rolePage = sysRoleMapper.selectPage(page, wrapper);
        List<SysRole> records = rolePage.getRecords();
        if (records == null || records.isEmpty()) {
            return PageResult.of(Collections.emptyList(), rolePage.getTotal(), rolePage.getCurrent(), rolePage.getSize());
        }

        // 批量统计各角色绑定用户数（单条 GROUP BY SQL，无 N+1）
        List<Long> roleIds = records.stream().map(SysRole::getId).collect(Collectors.toList());
        List<RoleUserCountVO> counts = sysRoleMapper.selectUserCountsByRoleIds(roleIds);
        Map<Long, Long> countMap = new HashMap<>(counts.size());
        for (RoleUserCountVO item : counts) {
            countMap.put(item.getRoleId(), item.getUserCount() != null ? item.getUserCount() : 0L);
        }

        List<RoleVO> voList = new ArrayList<>(records.size());
        for (SysRole role : records) {
            RoleVO vo = new RoleVO();
            BeanUtils.copyProperties(role, vo);
            vo.setUserCount(countMap.getOrDefault(role.getId(), 0L));
            voList.add(vo);
        }

        return PageResult.of(voList, rolePage.getTotal(), rolePage.getCurrent(), rolePage.getSize());
    }

    @Override
    public List<SysRole> listAllRoles() {
        return sysRoleMapper.selectList(new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getId));
    }

    @Override
    public RoleVO getRoleDetail(Long id) {
        SysRole role = sysRoleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "角色不存在");
        }
        RoleVO vo = new RoleVO();
        BeanUtils.copyProperties(role, vo);
        vo.setMenuIds(sysMenuMapper.selectMenuIdsByRoleId(id));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createRole(RoleSaveDTO dto) {
        String roleKey = dto.getRoleKey().trim();
        Long exists = sysRoleMapper.selectCount(
                new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleKey, roleKey)
        );
        if (exists != null && exists > 0) {
            throw new BusinessException("角色标识 [" + roleKey + "] 已存在");
        }

        SysRole role = new SysRole();
        role.setRoleName(dto.getRoleName().trim());
        role.setRoleKey(roleKey);
        role.setRemark(StringUtils.hasText(dto.getRemark()) ? dto.getRemark().trim() : null);
        sysRoleMapper.insert(role);

        if (dto.getMenuIds() != null && !dto.getMenuIds().isEmpty()) {
            replaceRoleMenus(role.getId(), dto.getMenuIds());
        }
        return role.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateRole(Long id, RoleSaveDTO dto) {
        SysRole existing = sysRoleMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "角色不存在");
        }

        String newKey = dto.getRoleKey().trim();
        if (CommonConstants.ROLE_ADMIN.equals(existing.getRoleKey()) && !CommonConstants.ROLE_ADMIN.equals(newKey)) {
            throw new BusinessException("超级管理员角色标识不允许修改");
        }

        Long duplicate = sysRoleMapper.selectCount(
                new LambdaQueryWrapper<SysRole>()
                        .eq(SysRole::getRoleKey, newKey)
                        .ne(SysRole::getId, id)
        );
        if (duplicate != null && duplicate > 0) {
            throw new BusinessException("角色标识 [" + newKey + "] 已被占用");
        }

        existing.setRoleName(dto.getRoleName().trim());
        existing.setRoleKey(newKey);
        existing.setRemark(StringUtils.hasText(dto.getRemark()) ? dto.getRemark().trim() : null);
        sysRoleMapper.updateById(existing);

        if (dto.getMenuIds() != null) {
            replaceRoleMenus(id, dto.getMenuIds());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignMenus(Long roleId, List<Long> menuIds) {
        SysRole existing = sysRoleMapper.selectById(roleId);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "角色不存在");
        }
        replaceRoleMenus(roleId, menuIds);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRole(Long id) {
        SysRole existing = sysRoleMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "角色不存在");
        }
        if (CommonConstants.ROLE_ADMIN.equals(existing.getRoleKey())) {
            throw new BusinessException("内置超级管理员角色不允许删除");
        }

        // 删除前校验是否仍绑定用户
        Long boundUsers = sysUserRoleMapper.selectCount(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getRoleId, id)
        );
        if (boundUsers != null && boundUsers > 0) {
            throw new BusinessException("该角色当前仍绑定 " + boundUsers + " 个用户，请先解除绑定后再删除");
        }

        sysRoleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, id));
        sysRoleMapper.deleteById(id);
    }

    private void replaceRoleMenus(Long roleId, List<Long> menuIds) {
        sysRoleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, roleId));
        if (menuIds == null || menuIds.isEmpty()) {
            return;
        }
        Set<Long> uniqueIds = new LinkedHashSet<>();
        for (Long mid : menuIds) {
            if (mid != null && mid > 0) {
                uniqueIds.add(mid);
            }
        }
        if (!uniqueIds.isEmpty()) {
            List<SysRoleMenu> list = uniqueIds.stream()
                    .map(mid -> new SysRoleMenu(roleId, mid))
                    .collect(Collectors.toList());
            sysRoleMenuMapper.batchInsert(list);
        }
    }
}
