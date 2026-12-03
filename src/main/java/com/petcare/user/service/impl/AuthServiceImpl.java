package com.petcare.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.petcare.common.constant.BizCode;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.constant.StatusConstants;
import com.petcare.common.exception.BizException;
import com.petcare.common.util.JwtUtil;
import com.petcare.common.util.PasswordUtil;
import com.petcare.common.util.TokenBlacklist;
import com.petcare.user.mapper.SysUserMapper;
import com.petcare.user.model.dto.LoginDTO;
import com.petcare.user.model.dto.RegisterDTO;
import com.petcare.user.model.entity.SysUser;
import com.petcare.user.model.vo.LoginVO;
import com.petcare.user.model.vo.UserSimpleVO;
import com.petcare.user.service.AuthService;
import io.jsonwebtoken.Claims;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 用户认证服务实现类。
 */
@Service
public class AuthServiceImpl implements AuthService {

    private final SysUserMapper sysUserMapper;

    public AuthServiceImpl(SysUserMapper sysUserMapper) {
        this.sysUserMapper = sysUserMapper;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserSimpleVO register(RegisterDTO dto) {
        long count = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, dto.getUsername())
                .or()
                .eq(SysUser::getPhone, dto.getPhone()));
        if (count > 0) {
            throw new BizException(BizCode.USER_ALREADY_EXISTS, "用户名或手机号已注册");
        }

        SysUser user = new SysUser();
        user.setRoleId(RoleCode.ROLE_ID_OWNER);
        user.setUsername(dto.getUsername().trim());
        user.setPasswordHash(PasswordUtil.hash(dto.getPassword()));
        user.setRealName(dto.getRealName().trim());
        user.setPhone(dto.getPhone().trim());
        user.setAvatarUrl("");
        user.setSpecialty("");
        user.setStatus(StatusConstants.USER_ACTIVE);
        sysUserMapper.insert(user);

        return sysUserMapper.selectUserSimpleById(user.getUserId());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public LoginVO login(LoginDTO dto) {
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, dto.getUsername().trim()));
        if (user == null || !PasswordUtil.matches(dto.getPassword(), user.getPasswordHash())) {
            throw new BizException(BizCode.LOGIN_FAILED, "账号或密码错误");
        }
        if (!Integer.valueOf(StatusConstants.USER_ACTIVE).equals(user.getStatus())) {
            throw new BizException(BizCode.USER_DISABLED, "账号已被禁用");
        }

        UserSimpleVO vo = sysUserMapper.selectUserSimpleById(user.getUserId());
        String token = JwtUtil.generateToken(vo.getUserId(), vo.getUsername(), vo.getRoleCode());
        return new LoginVO(token, vo);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void logout(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        try {
            Claims claims = JwtUtil.parseClaims(token);
            TokenBlacklist.add(token, claims.getExpiration());
        } catch (Exception ignored) {
            // Token 已过期或格式异常时无需重复拉黑，保持退出操作幂等
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public UserSimpleVO me(Long userId) {
        UserSimpleVO vo = sysUserMapper.selectUserSimpleById(userId);
        if (vo == null) {
            throw new BizException(BizCode.UNAUTHORIZED, "用户不存在或登录已失效");
        }
        return vo;
    }
}
