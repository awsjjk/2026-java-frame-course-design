package com.petcare.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petcare.user.model.entity.SysUser;
import com.petcare.user.model.vo.UserSimpleVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 系统用户 Mapper。
 */
public interface SysUserMapper extends BaseMapper<SysUser> {

    UserSimpleVO selectUserSimpleById(@Param("userId") Long userId);

    IPage<UserSimpleVO> selectUserPage(Page<UserSimpleVO> page,
                                       @Param("roleCode") String roleCode,
                                       @Param("keyword") String keyword,
                                       @Param("status") Integer status,
                                       @Param("sortBy") String sortBy,
                                       @Param("sortOrder") String sortOrder);

    List<UserSimpleVO> selectActiveDoctors();

    List<Map<String, Object>> countUsersGroupByRole();

    int batchUpdateStatus(@Param("userIds") List<Long> userIds, @Param("status") Integer status);
}
