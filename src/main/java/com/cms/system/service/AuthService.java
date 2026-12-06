package com.cms.system.service;

import com.cms.common.model.LoginUser;
import com.cms.system.dto.ChangePasswordDTO;
import com.cms.system.dto.LoginDTO;
import com.cms.system.dto.RegisterDTO;

import javax.servlet.http.HttpSession;

/**
 * 认证与账号安全业务接口（注册、登录、退出、修改密码）
 */
public interface AuthService {

    /**
     * 新用户注册（默认分配“内容编辑”角色）
     *
     * @param dto 注册参数
     * @return 新建用户 ID
     */
    Long register(RegisterDTO dto);

    /**
     * 用户登录校验并构建 Session 会话上下文（LoginUser、权限集合、可见菜单树）
     *
     * @param dto     登录参数
     * @param session HTTP 会话
     * @return 当前登录用户上下文
     */
    LoginUser login(LoginDTO dto, HttpSession session);

    /**
     * 退出登录并销毁会话
     *
     * @param session HTTP 会话
     */
    void logout(HttpSession session);

    /**
     * 当前登录用户修改个人密码（校验旧密码后销毁会话强制重登）
     *
     * @param dto     修改密码参数
     * @param session HTTP 会话
     */
    void changePassword(ChangePasswordDTO dto, HttpSession session);
}
