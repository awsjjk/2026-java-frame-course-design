package com.petcare.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petcare.common.constant.BizCode;
import com.petcare.common.constant.StatusConstants;
import com.petcare.common.exception.BizException;
import com.petcare.common.result.PageResult;
import com.petcare.common.util.PasswordUtil;
import com.petcare.user.mapper.SysRoleMapper;
import com.petcare.user.mapper.SysUserMapper;
import com.petcare.user.model.dto.StaffCreateDTO;
import com.petcare.user.model.entity.SysRole;
import com.petcare.user.model.entity.SysUser;
import com.petcare.user.model.vo.UserSimpleVO;
import com.petcare.user.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserServiceImpl implements UserService {

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;

    public UserServiceImpl(SysUserMapper sysUserMapper, SysRoleMapper sysRoleMapper) {
        this.sysUserMapper = sysUserMapper;
        this.sysRoleMapper = sysRoleMapper;
    }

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

    @Override
    public PageResult<UserSimpleVO> listUsers(String roleCode, String keyword, Integer status, long pageNum, long pageSize) {
        Page<UserSimpleVO> page = new Page<>(pageNum, pageSize);
        IPage<UserSimpleVO> result = sysUserMapper.selectUserPage(page, roleCode, keyword, status);
        return PageResult.of(result);
    }

    @Override
    public List<UserSimpleVO> listDoctors() {
        return sysUserMapper.selectActiveDoctors();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateUserStatus(Long userId, Integer status) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(BizCode.NOT_FOUND, "用户不存在");
        }
        SysUser update = new SysUser();
        update.setUserId(userId);
        update.setStatus(status);
        sysUserMapper.updateById(update);
    }
}
