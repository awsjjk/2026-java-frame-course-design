package com.petcare.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petcare.common.constant.BizCode;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.constant.StatusConstants;
import com.petcare.common.exception.BizException;
import com.petcare.common.result.PageResult;
import com.petcare.common.util.PasswordUtil;
import com.petcare.user.mapper.SysRoleMapper;
import com.petcare.user.mapper.SysUserMapper;
import com.petcare.user.model.dto.StaffCreateDTO;
import com.petcare.user.model.dto.UserBatchStatusDTO;
import com.petcare.user.model.dto.UserRoleUpdateDTO;
import com.petcare.user.model.entity.SysRole;
import com.petcare.user.model.entity.SysUser;
import com.petcare.user.model.vo.UserSimpleVO;
import com.petcare.user.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 系统用户与角色管理服务实现类。
 */
@Service
public class UserServiceImpl implements UserService {

    /**
     * 系统内置默认管理员用户名（默认不可修改角色与启停状态）。
     */
    public static final String DEFAULT_ADMIN_USERNAME = "admin";

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;

    public UserServiceImpl(SysUserMapper sysUserMapper, SysRoleMapper sysRoleMapper) {
        this.sysUserMapper = sysUserMapper;
        this.sysRoleMapper = sysRoleMapper;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserSimpleVO createStaff(StaffCreateDTO dto) {
        SysRole role = sysRoleMapper.selectById(dto.getRoleId());
        if (role == null) {
            throw new BizException(BizCode.ROLE_NOT_FOUND, "角色不存在");
        }

        long count = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, dto.getUsername().trim())
                .or()
                .eq(SysUser::getPhone, dto.getPhone().trim()));
        if (count > 0) {
            throw new BizException(BizCode.USER_ALREADY_EXISTS, "用户名或手机号已注册");
        }

        SysUser user = new SysUser();
        user.setRoleId(dto.getRoleId());
        user.setUsername(dto.getUsername().trim());
        user.setPasswordHash(PasswordUtil.hash(dto.getPassword()));
        user.setRealName(dto.getRealName().trim());
        user.setPhone(dto.getPhone().trim());
        user.setAvatarUrl("");
        user.setSpecialty(dto.getSpecialty() == null ? "" : dto.getSpecialty().trim());
        user.setStatus(StatusConstants.USER_ACTIVE);
        sysUserMapper.insert(user);

        return sysUserMapper.selectUserSimpleById(user.getUserId());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PageResult<UserSimpleVO> listUsers(String roleCode, String keyword, Integer status,
                                              String sortBy, String sortOrder, long pageNum, long pageSize) {
        String safeSortOrder = "asc".equalsIgnoreCase(sortOrder) ? "asc" : "desc";
        Page<UserSimpleVO> page = new Page<>(pageNum, pageSize);
        IPage<UserSimpleVO> result = sysUserMapper.selectUserPage(page, roleCode, keyword, status, sortBy, safeSortOrder);
        return PageResult.of(result);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<UserSimpleVO> listDoctors() {
        return sysUserMapper.selectActiveDoctors();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<SysRole> listRoles() {
        return sysRoleMapper.selectList(new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getRoleId));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateUserStatus(Long userId, Integer status) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(BizCode.NOT_FOUND, "用户不存在");
        }
        assertNotDefaultAdmin(user);
        SysUser update = new SysUser();
        update.setUserId(userId);
        update.setStatus(status);
        sysUserMapper.updateById(update);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchUpdateUserStatus(UserBatchStatusDTO dto, Long operatorId) {
        List<SysUser> targets = sysUserMapper.selectBatchIds(dto.getUserIds());
        for (SysUser target : targets) {
            assertNotDefaultAdmin(target);
        }
        if (StatusConstants.USER_DISABLED == dto.getStatus()
                && operatorId != null
                && dto.getUserIds().contains(operatorId)) {
            throw new BizException(BizCode.PARAM_ERROR, "不能批量禁用当前登录管理员自身账号");
        }
        return sysUserMapper.batchUpdateStatus(dto.getUserIds(), dto.getStatus());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserSimpleVO updateUserRole(Long userId, UserRoleUpdateDTO dto, Long operatorId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(BizCode.NOT_FOUND, "用户不存在");
        }
        assertNotDefaultAdmin(user);
        SysRole targetRole = sysRoleMapper.selectById(dto.getRoleId());
        if (targetRole == null) {
            throw new BizException(BizCode.ROLE_NOT_FOUND, "角色不存在");
        }
        if (operatorId != null && operatorId.equals(userId) && !RoleCode.ADMIN.equals(targetRole.getRoleCode())) {
            throw new BizException(BizCode.PARAM_ERROR, "不能修改当前登录管理员自身的角色");
        }

        SysUser update = new SysUser();
        update.setUserId(userId);
        update.setRoleId(targetRole.getRoleId());
        if (dto.getSpecialty() != null) {
            update.setSpecialty(dto.getSpecialty().trim());
        } else if (!RoleCode.DOCTOR.equals(targetRole.getRoleCode())) {
            update.setSpecialty("");
        }
        sysUserMapper.updateById(update);

        return sysUserMapper.selectUserSimpleById(userId);
    }

    /**
     * 拦截对系统内置默认管理员（{@code admin}）的任何状态或角色修改操作。
     */
    private void assertNotDefaultAdmin(SysUser user) {
        if (user != null && DEFAULT_ADMIN_USERNAME.equalsIgnoreCase(user.getUsername())) {
            throw new BizException(BizCode.PARAM_ERROR, "默认管理员账户不可修改");
        }
    }
}
