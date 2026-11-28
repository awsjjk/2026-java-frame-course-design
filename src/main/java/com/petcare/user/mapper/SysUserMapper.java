package com.petcare.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petcare.user.model.entity.SysUser;
import com.petcare.user.model.vo.UserSimpleVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface SysUserMapper extends BaseMapper<SysUser> {

    UserSimpleVO selectUserSimpleById(@Param("userId") Long userId);

    IPage<UserSimpleVO> selectUserPage(Page<UserSimpleVO> page,
                                       @Param("roleCode") String roleCode,
                                       @Param("keyword") String keyword,
                                       @Param("status") Integer status);

    List<UserSimpleVO> selectActiveDoctors();
}
