package com.petcare.user.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petcare.common.constant.BizCode;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.constant.StatusConstants;
import com.petcare.common.exception.BizException;
import com.petcare.common.result.PageResult;
import com.petcare.user.mapper.PetProfileMapper;
import com.petcare.user.mapper.SysUserMapper;
import com.petcare.user.model.dto.PetSaveDTO;
import com.petcare.user.model.entity.PetProfile;
import com.petcare.user.model.entity.SysUser;
import com.petcare.user.model.vo.PetSimpleVO;
import com.petcare.user.service.PetService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * 宠物档案管理服务实现类。
 */
@Service
public class PetServiceImpl implements PetService {

    private final PetProfileMapper petProfileMapper;
    private final SysUserMapper sysUserMapper;

    public PetServiceImpl(PetProfileMapper petProfileMapper, SysUserMapper sysUserMapper) {
        this.petProfileMapper = petProfileMapper;
        this.sysUserMapper = sysUserMapper;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public PetSimpleVO createPet(PetSaveDTO dto, Long currentUserId, String currentRole) {
        Long ownerId = RoleCode.OWNER.equals(currentRole) || dto.getOwnerId() == null
                ? currentUserId
                : dto.getOwnerId();

        SysUser owner = sysUserMapper.selectById(ownerId);
        if (owner == null) {
            throw new BizException(BizCode.NOT_FOUND, "指定宠主不存在");
        }

        PetProfile pet = new PetProfile();
        pet.setOwnerId(ownerId);
        applyFields(pet, dto);
        pet.setIsDeleted(StatusConstants.NOT_DELETED);
        petProfileMapper.insert(pet);

        return petProfileMapper.selectPetSimpleById(pet.getPetId());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PageResult<PetSimpleVO> listPets(String species, String keyword, String sortBy, String sortOrder,
                                            long pageNum, long pageSize, Long currentUserId, String currentRole) {
        Long ownerFilter = RoleCode.OWNER.equals(currentRole) ? currentUserId : null;
        String safeSortOrder = "asc".equalsIgnoreCase(sortOrder) ? "asc" : "desc";
        Page<PetSimpleVO> page = new Page<>(pageNum, pageSize);
        IPage<PetSimpleVO> result = petProfileMapper.selectPetPage(page, ownerFilter, species, keyword, sortBy, safeSortOrder);
        return PageResult.of(result);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public PetSimpleVO updatePet(Long petId, PetSaveDTO dto, Long currentUserId, String currentRole) {
        PetProfile existing = requireAccessiblePet(petId, currentUserId, currentRole);
        applyFields(existing, dto);
        petProfileMapper.updateById(existing);
        return petProfileMapper.selectPetSimpleById(petId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deletePet(Long petId, Long currentUserId, String currentRole) {
        requireAccessiblePet(petId, currentUserId, currentRole);
        petProfileMapper.deleteById(petId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchDeletePets(List<Long> petIds) {
        if (petIds == null || petIds.isEmpty()) {
            return 0;
        }
        return petProfileMapper.deleteBatchIds(petIds);
    }

    /**
     * 校验宠物档案存在且未被删除，若当前用户为宠主则额外校验归属关系。
     */
    private PetProfile requireAccessiblePet(Long petId, Long currentUserId, String currentRole) {
        PetProfile pet = petProfileMapper.selectById(petId);
        if (pet == null || !Integer.valueOf(StatusConstants.NOT_DELETED).equals(pet.getIsDeleted())) {
            throw new BizException(BizCode.NOT_FOUND, "宠物档案不存在");
        }
        if (RoleCode.OWNER.equals(currentRole) && !pet.getOwnerId().equals(currentUserId)) {
            throw new BizException(BizCode.PET_NOT_OWNED, "非本人名下宠物，禁止越权操作");
        }
        return pet;
    }

    private void applyFields(PetProfile pet, PetSaveDTO dto) {
        pet.setPetName(dto.getPetName().trim());
        pet.setSpecies(dto.getSpecies().trim());
        pet.setBreed(dto.getBreed() == null ? "" : dto.getBreed().trim());
        pet.setGender(dto.getGender() == null ? StatusConstants.PET_GENDER_UNKNOWN : dto.getGender());
        pet.setBirthDate(dto.getBirthDate());
        pet.setWeightKg(dto.getWeightKg() == null ? BigDecimal.ZERO : dto.getWeightKg());
        pet.setIsNeutered(dto.getIsNeutered() == null ? 0 : dto.getIsNeutered());
        pet.setAllergyNote(dto.getAllergyNote() == null ? "" : dto.getAllergyNote().trim());
        pet.setPhotoUrl(dto.getPhotoUrl() == null ? "" : dto.getPhotoUrl().trim());
    }
}
