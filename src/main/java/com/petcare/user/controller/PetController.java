package com.petcare.user.controller;

import com.petcare.common.annotation.AuditLog;
import com.petcare.common.annotation.RequireRole;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.context.UserContext;
import com.petcare.common.result.PageResult;
import com.petcare.common.result.Result;
import com.petcare.user.model.dto.PetBatchDeleteDTO;
import com.petcare.user.model.dto.PetSaveDTO;
import com.petcare.user.model.vo.PetSimpleVO;
import com.petcare.user.service.PetService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 宠物档案管理控制器。
 * <p>
 * 提供宠物建档、分页检索、资料更新与逻辑删除接口，并对宠主角色强制执行名下宠物归属校验。
 */
@RestController
@RequestMapping("/api/pets")
public class PetController {

    private final PetService petService;

    public PetController(PetService petService) {
        this.petService = petService;
    }

    /**
     * 新增宠物档案接口。
     *
     * @param dto 宠物档案信息
     * @return 创建后的宠物档案摘要
     */
    @RequireRole({RoleCode.OWNER, RoleCode.STAFF, RoleCode.ADMIN})
    @AuditLog(module = "USER", action = "新增宠物档案")
    @PostMapping
    public Result<PetSimpleVO> createPet(@Validated @RequestBody PetSaveDTO dto) {
        return Result.success(petService.createPet(dto, UserContext.getUserId(), UserContext.getRoleCode()));
    }

    /**
     * 分页查询宠物档案接口（宠主仅可见本人名下宠物，院内人员可查看全部，支持物种筛选与多维排序）。
     *
     * @param species   物种筛选（可选）
     * @param keyword   模糊关键词（匹配宠物名/宠主姓名/手机号，可选）
     * @param sortBy    排序字段（pet_id / weight_kg / created_at，可选）
     * @param sortOrder 排序方向（asc / desc，可选）
     * @param pageNum   当前页码
     * @param pageSize  每页条数
     * @return 宠物档案分页结果
     */
    @GetMapping
    public Result<PageResult<PetSimpleVO>> listPets(
            @RequestParam(required = false) String species,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String sortOrder,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(petService.listPets(species, keyword, sortBy, sortOrder, pageNum, pageSize,
                UserContext.getUserId(), UserContext.getRoleCode()));
    }

    /**
     * 更新指定宠物档案接口。
     *
     * @param petId 目标宠物 ID
     * @param dto   更新后的宠物档案字段
     * @return 更新后的宠物档案摘要
     */
    @RequireRole({RoleCode.OWNER, RoleCode.STAFF, RoleCode.ADMIN})
    @AuditLog(module = "USER", action = "编辑宠物档案")
    @PutMapping("/{petId}")
    public Result<PetSimpleVO> updatePet(@PathVariable Long petId,
                                         @Validated @RequestBody PetSaveDTO dto) {
        return Result.success(petService.updatePet(petId, dto, UserContext.getUserId(), UserContext.getRoleCode()));
    }

    /**
     * 逻辑删除指定宠物档案接口。
     *
     * @param petId 目标宠物 ID
     * @return 空成功响应
     */
    @RequireRole({RoleCode.OWNER, RoleCode.STAFF, RoleCode.ADMIN})
    @AuditLog(module = "USER", action = "逻辑删除宠物档案")
    @DeleteMapping("/{petId}")
    public Result<Void> deletePet(@PathVariable Long petId) {
        petService.deletePet(petId, UserContext.getUserId(), UserContext.getRoleCode());
        return Result.success();
    }

    /**
     * 管理员批量逻辑删除宠物档案接口。
     *
     * @param dto 待删除宠物 ID 列表
     * @return 实际删除的记录数
     */
    @RequireRole({RoleCode.ADMIN})
    @AuditLog(module = "USER", action = "批量逻辑删除宠物档案")
    @DeleteMapping("/batch")
    public Result<Integer> batchDeletePets(@Validated @RequestBody PetBatchDeleteDTO dto) {
        return Result.success(petService.batchDeletePets(dto.getPetIds()));
    }
}
