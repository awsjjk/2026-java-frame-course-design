package com.cms.system.service;

import com.cms.common.result.PageResult;
import com.cms.system.dto.UserCreateDTO;
import com.cms.system.dto.UserUpdateDTO;
import com.cms.system.vo.UserVO;

import java.util.List;

/**
 * 系统用户管理业务接口
 */
public interface SysUserService {

    /**
     * 分页检索用户列表（批量 IN 回填角色标签，消除 N+1 查询）
     */
    PageResult<UserVO> pageUsers(int pageNum, int pageSize, String username, String deptName, Integer status);

    /**
     * 查询单个用户详情（含已分配角色）
     */
    UserVO getUserDetail(Long id);

    /**
     * 后台新增用户并分配角色
     */
    Long createUser(UserCreateDTO dto);

    /**
     * 编辑用户信息及可选角色更新
     */
    void updateUser(Long id, UserUpdateDTO dto);

    /**
     * 启用/禁用用户账号（禁止禁用自身）
     */
    void updateStatus(Long id, Integer status);

    /**
     * 管理员重置用户密码
     */
    void resetPassword(Long id, String newPassword);

    /**
     * 动态分配用户角色（事务内先删后插）
     */
    void assignRoles(Long id, List<Long> roleIds);

    /**
     * 逻辑删除用户（禁止删除自身与超级管理员）
     */
    void deleteUser(Long id);
}
