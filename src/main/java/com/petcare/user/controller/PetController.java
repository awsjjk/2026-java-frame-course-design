package com.petcare.user.controller;

import com.petcare.common.annotation.AuditLog;
import com.petcare.common.annotation.RequireRole;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.context.UserContext;
import com.petcare.common.result.PageResult;
import com.petcare.common.result.Result;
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

@RestController
@RequestMapping("/api/pets")
public class PetController {

    private final PetService petService;

    public PetController(PetService petService) {
        this.petService = petService;
    }

    @RequireRole({RoleCode.OWNER, RoleCode.STAFF, RoleCode.ADMIN})
    @AuditLog(module = "USER", action = "新增宠物档案")
    @PostMapping
    public Result<PetSimpleVO> createPet(@Validated @RequestBody PetSaveDTO dto) {
        return Result.success(petService.createPet(dto, UserContext.getUserId(), UserContext.getRoleCode()));
    }

    @GetMapping
    public Result<PageResult<PetSimpleVO>> listPets(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(petService.listPets(keyword, pageNum, pageSize, UserContext.getUserId(), UserContext.getRoleCode()));
    }

    @RequireRole({RoleCode.OWNER, RoleCode.STAFF, RoleCode.ADMIN})
    @AuditLog(module = "USER", action = "编辑宠物档案")
    @PutMapping("/{petId}")
    public Result<PetSimpleVO> updatePet(@PathVariable Long petId,
                                         @Validated @RequestBody PetSaveDTO dto) {
        return Result.success(petService.updatePet(petId, dto, UserContext.getUserId(), UserContext.getRoleCode()));
    }

    @RequireRole({RoleCode.OWNER, RoleCode.STAFF, RoleCode.ADMIN})
    @AuditLog(module = "USER", action = "逻辑删除宠物档案")
    @DeleteMapping("/{petId}")
    public Result<Void> deletePet(@PathVariable Long petId) {
        petService.deletePet(petId, UserContext.getUserId(), UserContext.getRoleCode());
        return Result.success();
    }
}
