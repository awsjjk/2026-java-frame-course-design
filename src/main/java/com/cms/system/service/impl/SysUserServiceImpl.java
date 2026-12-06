package com.cms.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cms.common.constant.CommonConstants;
import com.cms.common.constant.ResultCode;
import com.cms.common.exception.BusinessException;
import com.cms.common.result.PageResult;
import com.cms.common.util.PasswordUtil;
import com.cms.common.util.SessionUtil;
import com.cms.system.dto.UserCreateDTO;
import com.cms.system.dto.UserUpdateDTO;
import com.cms.system.entity.SysUser;
import com.cms.system.entity.SysUserRole;
import com.cms.system.mapper.SysRoleMapper;
import com.cms.system.mapper.SysUserMapper;
import com.cms.system.mapper.SysUserRoleMapper;
import com.cms.system.service.SysUserService;
import com.cms.system.vo.UserRoleVO;
import com.cms.system.vo.UserVO;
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
 * 系统用户管理业务实现
 * 用户分页列表采用“分页查用户 + 单条 IN 联表批量回填角色”方案，彻底消除 N+1 查询瓶颈。
 */
@Service
public class SysUserServiceImpl implements SysUserService {

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private SysRoleMapper sysRoleMapper;

    @Autowired
    private SysUserRoleMapper sysUserRoleMapper;

    @Override
    public PageResult<UserVO> pageUsers(int pageNum, int pageSize, String username, String deptName, Integer status) {
        Page<SysUser> page = new Page<>(Math.max(1, pageNum), Math.min(100, Math.max(1, pageSize)));
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(username)) {
            String kw = username.trim();
            wrapper.and(w -> w.like(SysUser::getUsername, kw).or().like(SysUser::getNickname, kw));
        }
        if (StringUtils.hasText(deptName)) {
            wrapper.like(SysUser::getDeptName, deptName.trim());
        }
        if (status != null) {
            wrapper.eq(SysUser::getStatus, status);
        }
        wrapper.orderByDesc(SysUser::getId);

        Page<SysUser> userPage = sysUserMapper.selectPage(page, wrapper);
        List<SysUser> records = userPage.getRecords();
        if (records == null || records.isEmpty()) {
            return PageResult.of(Collections.emptyList(), userPage.getTotal(), userPage.getCurrent(), userPage.getSize());
        }

        // 消除 N+1：提取当前页 userIds 执行 1 次 IN 联表查询后按 userId 分组回填角色标签
        List<Long> userIds = records.stream().map(SysUser::getId).collect(Collectors.toList());
        List<UserRoleVO> allUserRoles = sysRoleMapper.selectRolesByUserIds(userIds);
        Map<Long, List<UserRoleVO>> roleGroupMap = new HashMap<>(userIds.size());
        for (UserRoleVO ur : allUserRoles) {
            roleGroupMap.computeIfAbsent(ur.getUserId(), k -> new ArrayList<>()).add(ur);
        }

        List<UserVO> voList = new ArrayList<>(records.size());
        for (SysUser user : records) {
            UserVO vo = new UserVO();
            BeanUtils.copyProperties(user, vo);
            List<UserRoleVO> userRoles = roleGroupMap.getOrDefault(user.getId(), Collections.emptyList());
            vo.setRoles(userRoles);
            vo.setRoleIds(userRoles.stream().map(UserRoleVO::getRoleId).collect(Collectors.toList()));
            voList.add(vo);
        }

        return PageResult.of(voList, userPage.getTotal(), userPage.getCurrent(), userPage.getSize());
    }

    @Override
    public UserVO getUserDetail(Long id) {
        SysUser user = sysUserMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        UserVO vo = new UserVO();
        BeanUtils.copyProperties(user, vo);
        List<UserRoleVO> userRoles = sysRoleMapper.selectRolesByUserIds(Collections.singletonList(id));
        vo.setRoles(userRoles);
        vo.setRoleIds(userRoles.stream().map(UserRoleVO::getRoleId).collect(Collectors.toList()));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createUser(UserCreateDTO dto) {
        String username = dto.getUsername().trim();
        if (sysUserMapper.countByUsernameIncludeDeleted(username) > 0) {
            throw new BusinessException("用户名 [" + username + "] 已存在");
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(PasswordUtil.encode(dto.getPassword()));
        user.setNickname(dto.getNickname().trim());
        user.setDeptName(StringUtils.hasText(dto.getDeptName()) ? dto.getDeptName().trim() : null);
        user.setEmail(StringUtils.hasText(dto.getEmail()) ? dto.getEmail().trim() : null);
        user.setPhone(StringUtils.hasText(dto.getPhone()) ? dto.getPhone().trim() : null);
        user.setStatus(dto.getStatus() == null ? CommonConstants.STATUS_ENABLED : dto.getStatus());
        user.setIsDeleted(CommonConstants.NOT_DELETED);
        sysUserMapper.insert(user);

        if (dto.getRoleIds() != null && !dto.getRoleIds().isEmpty()) {
            replaceUserRoles(user.getId(), dto.getRoleIds());
        }
        return user.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateUser(Long id, UserUpdateDTO dto) {
        SysUser existing = sysUserMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }

        Long currentUserId = SessionUtil.getCurrentUserId();
        if (dto.getStatus() != null && dto.getStatus() == CommonConstants.STATUS_DISABLED) {
            if (id.equals(currentUserId)) {
                throw new BusinessException("不能禁用当前正在登录的账号");
            }
            if (CommonConstants.ROLE_ADMIN.equals(existing.getUsername())) {
                throw new BusinessException("不能禁用系统内置管理员账号");
            }
        }

        existing.setNickname(dto.getNickname().trim());
        existing.setDeptName(StringUtils.hasText(dto.getDeptName()) ? dto.getDeptName().trim() : null);
        existing.setEmail(StringUtils.hasText(dto.getEmail()) ? dto.getEmail().trim() : null);
        existing.setPhone(StringUtils.hasText(dto.getPhone()) ? dto.getPhone().trim() : null);
        if (dto.getStatus() != null) {
            existing.setStatus(dto.getStatus());
        }
        sysUserMapper.updateById(existing);

        if (dto.getRoleIds() != null) {
            replaceUserRoles(id, dto.getRoleIds());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, Integer status) {
        SysUser existing = sysUserMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        Long currentUserId = SessionUtil.getCurrentUserId();
        if (status == CommonConstants.STATUS_DISABLED) {
            if (id.equals(currentUserId)) {
                throw new BusinessException("不能禁用当前正在登录的账号");
            }
            if (CommonConstants.ROLE_ADMIN.equals(existing.getUsername())) {
                throw new BusinessException("不能禁用系统内置管理员账号");
            }
        }

        SysUser update = new SysUser();
        update.setId(id);
        update.setStatus(status);
        sysUserMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetPassword(Long id, String newPassword) {
        SysUser existing = sysUserMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        SysUser update = new SysUser();
        update.setId(id);
        update.setPassword(PasswordUtil.encode(newPassword));
        sysUserMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignRoles(Long id, List<Long> roleIds) {
        SysUser existing = sysUserMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        replaceUserRoles(id, roleIds);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(Long id) {
        SysUser existing = sysUserMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        Long currentUserId = SessionUtil.getCurrentUserId();
        if (id.equals(currentUserId)) {
            throw new BusinessException("不能删除当前正在登录的账号");
        }
        if (CommonConstants.ROLE_ADMIN.equals(existing.getUsername())) {
            throw new BusinessException("不能删除系统内置管理员账号");
        }
        sysUserMapper.deleteById(id);
    }

    private void replaceUserRoles(Long userId, List<Long> roleIds) {
        sysUserRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }
        Set<Long> uniqueIds = new LinkedHashSet<>();
        for (Long rid : roleIds) {
            if (rid != null && rid > 0) {
                uniqueIds.add(rid);
            }
        }
        if (!uniqueIds.isEmpty()) {
            List<SysUserRole> list = uniqueIds.stream()
                    .map(rid -> new SysUserRole(userId, rid))
                    .collect(Collectors.toList());
            sysUserRoleMapper.batchInsert(list);
        }
    }
}
