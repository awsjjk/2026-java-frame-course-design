package com.cms.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cms.common.constant.CommonConstants;
import com.cms.common.exception.BusinessException;
import com.cms.common.model.LoginUser;
import com.cms.common.util.PasswordUtil;
import com.cms.common.util.SessionUtil;
import com.cms.system.dto.ChangePasswordDTO;
import com.cms.system.dto.LoginDTO;
import com.cms.system.dto.RegisterDTO;
import com.cms.system.entity.SysMenu;
import com.cms.system.entity.SysRole;
import com.cms.system.entity.SysUser;
import com.cms.system.entity.SysUserRole;
import com.cms.system.mapper.SysMenuMapper;
import com.cms.system.mapper.SysRoleMapper;
import com.cms.system.mapper.SysUserMapper;
import com.cms.system.mapper.SysUserRoleMapper;
import com.cms.system.service.AuthService;
import com.cms.system.service.SysMenuService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import javax.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 认证与账号安全业务实现
 */
@Service
public class AuthServiceImpl implements AuthService {

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private SysRoleMapper sysRoleMapper;

    @Autowired
    private SysMenuMapper sysMenuMapper;

    @Autowired
    private SysUserRoleMapper sysUserRoleMapper;

    @Autowired
    private SysMenuService sysMenuService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long register(RegisterDTO dto) {
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new BusinessException("两次输入的密码不一致");
        }

        String username = dto.getUsername().trim();
        if (sysUserMapper.countByUsernameIncludeDeleted(username) > 0) {
            throw new BusinessException("用户名已被占用，请更换其他用户名");
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(PasswordUtil.encode(dto.getPassword()));
        user.setNickname(dto.getNickname().trim());
        user.setDeptName(StringUtils.hasText(dto.getDeptName()) ? dto.getDeptName().trim() : "采编部");
        user.setEmail(StringUtils.hasText(dto.getEmail()) ? dto.getEmail().trim() : null);
        user.setPhone(StringUtils.hasText(dto.getPhone()) ? dto.getPhone().trim() : null);
        user.setStatus(CommonConstants.STATUS_ENABLED);
        user.setIsDeleted(CommonConstants.NOT_DELETED);
        sysUserMapper.insert(user);

        // 新注册账号默认分配“内容编辑”角色（role_key = editor）
        SysRole editorRole = sysRoleMapper.selectOne(
                new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleKey, CommonConstants.ROLE_EDITOR)
        );
        if (editorRole != null) {
            sysUserRoleMapper.insert(new SysUserRole(user.getId(), editorRole.getId()));
        }

        return user.getId();
    }

    @Override
    public LoginUser login(LoginDTO dto, HttpSession session) {
        String username = dto.getUsername().trim();
        SysUser user = sysUserMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username)
        );
        if (user == null || !PasswordUtil.matches(dto.getPassword(), user.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != CommonConstants.STATUS_ENABLED) {
            throw new BusinessException("该账号已被禁用，请联系管理员");
        }

        // 查询角色集合
        List<SysRole> roles = sysRoleMapper.selectRolesByUserId(user.getId());
        Set<String> roleKeys = roles.stream()
                .map(SysRole::getRoleKey)
                .filter(StringUtils::hasText)
                .collect(Collectors.toCollection(HashSet::new));

        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(user.getId());
        loginUser.setUsername(user.getUsername());
        loginUser.setNickname(user.getNickname());
        loginUser.setDeptName(user.getDeptName());
        loginUser.setRoleKeys(roleKeys);

        // 查询菜单与权限标识：超级管理员拥有全量菜单与权限
        List<SysMenu> userMenus;
        if (loginUser.isAdmin()) {
            userMenus = sysMenuService.listAllMenus();
        } else {
            userMenus = sysMenuMapper.selectMenusByUserId(user.getId());
        }

        Set<String> perms = userMenus.stream()
                .map(SysMenu::getPerms)
                .filter(StringUtils::hasText)
                .collect(Collectors.toCollection(HashSet::new));
        loginUser.setPerms(perms);

        // 构造左侧边栏可见菜单树（仅保留目录 M 与可见菜单 C，并过滤无可见子菜单的空目录）
        List<SysMenu> navMenus = buildVisibleNavTree(userMenus);

        session.setAttribute(CommonConstants.SESSION_LOGIN_USER, loginUser);
        session.setAttribute(CommonConstants.SESSION_PERMS, perms);
        session.setAttribute(CommonConstants.SESSION_MENUS, navMenus);

        return loginUser;
    }

    @Override
    public void logout(HttpSession session) {
        if (session != null) {
            session.invalidate();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(ChangePasswordDTO dto, HttpSession session) {
        LoginUser loginUser = SessionUtil.requireLoginUser();
        if (!dto.getNewPassword().equals(dto.getConfirmPassword())) {
            throw new BusinessException("两次输入的新密码不一致");
        }
        if (dto.getOldPassword().equals(dto.getNewPassword())) {
            throw new BusinessException("新密码不能与原密码相同");
        }

        SysUser user = sysUserMapper.selectById(loginUser.getUserId());
        if (user == null) {
            throw new BusinessException("当前用户不存在");
        }
        if (!PasswordUtil.matches(dto.getOldPassword(), user.getPassword())) {
            throw new BusinessException("原密码不正确");
        }

        SysUser update = new SysUser();
        update.setId(user.getId());
        update.setPassword(PasswordUtil.encode(dto.getNewPassword()));
        sysUserMapper.updateById(update);

        // 修改密码成功后强制销毁会话要求重新登录
        if (session != null) {
            session.invalidate();
        }
    }

    /**
     * 过滤出可见的目录(M)和页面菜单(C)并组装树，去除没有任何可见子菜单的空目录
     */
    private List<SysMenu> buildVisibleNavTree(List<SysMenu> userMenus) {
        if (userMenus == null || userMenus.isEmpty()) {
            return new ArrayList<>();
        }
        List<SysMenu> navCandidates = new ArrayList<>();
        for (SysMenu menu : userMenus) {
            if (menu.getIsVisible() != null && menu.getIsVisible() == 1
                    && ("M".equals(menu.getMenuType()) || "C".equals(menu.getMenuType()))) {
                navCandidates.add(menu);
            }
        }
        List<SysMenu> tree = sysMenuService.buildMenuTree(navCandidates);
        List<SysMenu> result = new ArrayList<>();
        for (SysMenu root : tree) {
            if ("M".equals(root.getMenuType())) {
                if (root.getChildren() != null && !root.getChildren().isEmpty()) {
                    result.add(root);
                }
            } else {
                result.add(root);
            }
        }
        return result;
    }
}
