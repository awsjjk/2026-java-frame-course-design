package com.cms.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cms.system.entity.SysRole;
import com.cms.system.vo.RoleUserCountVO;
import com.cms.system.vo.UserRoleVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 系统角色 Mapper
 */
public interface SysRoleMapper extends BaseMapper<SysRole> {

    /**
     * 查询指定用户拥有的全部角色
     *
     * @param userId 用户 ID
     * @return 角色列表
     */
    List<SysRole> selectRolesByUserId(@Param("userId") Long userId);

    /**
     * 批量查询多个用户的角色信息（单条 IN 联表 SQL，消除用户分页列表 N+1 查询）
     *
     * @param userIds 用户 ID 集合
     * @return 用户角色关联视图列表
     */
    List<UserRoleVO> selectRolesByUserIds(@Param("userIds") List<Long> userIds);

    /**
     * 批量统计各角色绑定的有效用户数量（避免角色列表逐行 COUNT 的 N+1 查询）
     *
     * @param roleIds 角色 ID 集合
     * @return 角色用户数统计列表
     */
    List<RoleUserCountVO> selectUserCountsByRoleIds(@Param("roleIds") List<Long> roleIds);
}
