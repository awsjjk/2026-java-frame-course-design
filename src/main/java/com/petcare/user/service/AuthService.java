package com.petcare.user.service;

import com.petcare.user.model.dto.LoginDTO;
import com.petcare.user.model.dto.RegisterDTO;
import com.petcare.user.model.vo.LoginVO;
import com.petcare.user.model.vo.UserSimpleVO;

/**
 * 用户认证服务接口。
 * <p>
 * 负责宠主自助注册、账号密码登录签发 JWT、主动退出登录失效 Token 以及查询当前登录用户信息。
 */
public interface AuthService {

    /**
     * 宠主自助注册账号（默认绑定 {@code OWNER} 角色）。
     *
     * @param dto 注册参数
     * @return 注册成功后的用户脱敏信息
     */
    UserSimpleVO register(RegisterDTO dto);

    /**
     * 校验账号密码与账号状态并签发 JWT 令牌。
     *
     * @param dto 登录凭证
     * @return 登录结果（包含 JWT 令牌与用户信息）
     */
    LoginVO login(LoginDTO dto);

    /**
     * 主动退出登录，将当前 JWT 加入服务端黑名单以防止退出后继续使用。
     *
     * @param token 当前请求携带的 JWT 字符串
     */
    void logout(String token);

    /**
     * 根据当前登录用户 ID 查询脱敏个人资料。
     *
     * @param userId 当前登录用户 ID
     * @return 用户脱敏信息
     */
    UserSimpleVO me(Long userId);
}
