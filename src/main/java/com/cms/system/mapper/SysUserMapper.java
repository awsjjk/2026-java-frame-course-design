package com.cms.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cms.system.entity.SysUser;
import org.apache.ibatis.annotations.Param;

/**
 * 系统用户 Mapper
 */
public interface SysUserMapper extends BaseMapper<SysUser> {

    /**
     * 统计指定用户名记录数（包含已逻辑删除的记录，避免触发唯一索引 uk_username 冲突）
     *
     * @param username 登录账号
     * @return 记录数
     */
    int countByUsernameIncludeDeleted(@Param("username") String username);
}
