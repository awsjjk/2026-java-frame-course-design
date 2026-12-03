package com.petcare.user.service;

import com.petcare.common.result.PageResult;
import com.petcare.user.model.dto.PetSaveDTO;
import com.petcare.user.model.vo.PetSimpleVO;

import java.util.List;

/**
 * 宠物档案管理服务接口。
 */
public interface PetService {

    /**
     * 新建宠物档案。
     *
     * @param dto           宠物档案信息
     * @param currentUserId 当前登录用户 ID
     * @param currentRole   当前登录用户角色编码
     * @return 新创建的宠物档案视图
     */
    PetSimpleVO createPet(PetSaveDTO dto, Long currentUserId, String currentRole);

    /**
     * 分页查询宠物档案（自动根据角色隔离宠主数据权限，支持按物种筛选与多维排序）。
     *
     * @param species       物种筛选（猫/狗/异宠，可选）
     * @param keyword       模糊搜索关键词（可选）
     * @param sortBy        排序字段（pet_id / weight_kg / created_at，可选）
     * @param sortOrder     排序方向（asc / desc，可选）
     * @param pageNum       当前页码
     * @param pageSize      每页条数
     * @param currentUserId 当前登录用户 ID
     * @param currentRole   当前登录用户角色编码
     * @return 宠物档案分页结果
     */
    PageResult<PetSimpleVO> listPets(String species, String keyword, String sortBy, String sortOrder,
                                     long pageNum, long pageSize, Long currentUserId, String currentRole);

    /**
     * 编辑指定宠物档案（校验宠物存在性与归属权）。
     *
     * @param petId         宠物 ID
     * @param dto           更新参数
     * @param currentUserId 当前登录用户 ID
     * @param currentRole   当前登录用户角色编码
     * @return 更新后的宠物档案视图
     */
    PetSimpleVO updatePet(Long petId, PetSaveDTO dto, Long currentUserId, String currentRole);

    /**
     * 逻辑删除指定宠物档案（校验宠物存在性与归属权）。
     *
     * @param petId         宠物 ID
     * @param currentUserId 当前登录用户 ID
     * @param currentRole   当前登录用户角色编码
     */
    void deletePet(Long petId, Long currentUserId, String currentRole);

    /**
     * 管理员批量逻辑删除宠物档案（基于 MyBatis-Plus {@code @TableLogic}）。
     *
     * @param petIds 待删除的宠物 ID 列表
     * @return 实际删除的记录数
     */
    int batchDeletePets(List<Long> petIds);
}
