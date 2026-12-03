package com.petcare.user.service;

import com.petcare.common.result.PageResult;
import com.petcare.user.model.dto.StaffCreateDTO;
import com.petcare.user.model.dto.UserRoleUpdateDTO;
import com.petcare.user.model.entity.SysRole;
import com.petcare.user.model.vo.UserSimpleVO;

import java.util.List;

/**
 * 系统用户与角色管理服务接口。
 * <p>
 * 提供员工账号创建、用户分页查询、活跃医生列表、账号启停以及管理员角色分配能力。
 */
public interface UserService {

    /**
     * 创建院内员工账号（医生/前台/管理员）。
     *
     * @param dto 员工创建参数
     * @return 创建后的用户脱敏信息
     */
    UserSimpleVO createStaff(StaffCreateDTO dto);

    /**
     * 按角色编码、关键词与状态分页检索系统用户。
     *
     * @param roleCode 角色编码（可选）
     * @param keyword  模糊搜索关键词，匹配用户名/姓名/手机号（可选）
     * @param status   账号状态：0禁用 1正常（可选）
     * @param pageNum  当前页码
     * @param pageSize 每页条数
     * @return 用户分页结果
     */
    PageResult<UserSimpleVO> listUsers(String roleCode, String keyword, Integer status, long pageNum, long pageSize);

    /**
     * 查询所有处于正常状态的执业兽医列表。
     *
     * @return 执业兽医脱敏列表
     */
    List<UserSimpleVO> listDoctors();

    /**
     * 查询系统预置的全部角色字典列表。
     *
     * @return 角色列表
     */
    List<SysRole> listRoles();

    /**
     * 修改指定用户的启停状态。
     *
     * @param userId 目标用户 ID
     * @param status 目标状态（0禁用 1正常）
     */
    void updateUserStatus(Long userId, Integer status);

    /**
     * 管理员为指定用户重新分配角色，并可同步更新医生擅长科室。
     *
     * @param userId     目标用户 ID
     * @param dto        角色变更参数
     * @param operatorId 当前操作的管理员 ID（用于防止自我降级）
     * @return 变更后的用户脱敏信息
     */
    UserSimpleVO updateUserRole(Long userId, UserRoleUpdateDTO dto, Long operatorId);
}
