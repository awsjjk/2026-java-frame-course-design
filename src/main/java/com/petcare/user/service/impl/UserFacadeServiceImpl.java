package com.petcare.user.service.impl;

import com.petcare.common.constant.BizCode;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.constant.StatusConstants;
import com.petcare.common.exception.BizException;
import com.petcare.user.mapper.PetProfileMapper;
import com.petcare.user.mapper.SysUserMapper;
import com.petcare.user.model.vo.PetSimpleVO;
import com.petcare.user.model.vo.UserSimpleVO;
import com.petcare.user.service.UserFacadeService;
import org.springframework.stereotype.Service;

/**
 * 跨模块用户与宠物基础校验门面服务实现类。
 */
@Service
public class UserFacadeServiceImpl implements UserFacadeService {

    private final SysUserMapper sysUserMapper;
    private final PetProfileMapper petProfileMapper;

    public UserFacadeServiceImpl(SysUserMapper sysUserMapper, PetProfileMapper petProfileMapper) {
        this.sysUserMapper = sysUserMapper;
        this.petProfileMapper = petProfileMapper;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public UserSimpleVO getUserSimpleById(Long userId) {
        if (userId == null) {
            return null;
        }
        return sysUserMapper.selectUserSimpleById(userId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PetSimpleVO verifyPetOwnership(Long petId, Long ownerId) {
        if (petId == null || ownerId == null) {
            throw new BizException(BizCode.PET_NOT_OWNED, "非本人名下宠物，禁止越权操作");
        }
        PetSimpleVO pet = petProfileMapper.selectPetSimpleById(petId);
        if (pet == null || !ownerId.equals(pet.getOwnerId())) {
            throw new BizException(BizCode.PET_NOT_OWNED, "非本人名下宠物，禁止越权操作");
        }
        return pet;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void verifyActiveDoctor(Long doctorId) {
        if (doctorId == null) {
            throw new BizException(BizCode.NOT_FOUND, "执业医生不存在");
        }
        UserSimpleVO user = sysUserMapper.selectUserSimpleById(doctorId);
        if (user == null || !RoleCode.DOCTOR.equals(user.getRoleCode())) {
            throw new BizException(BizCode.NOT_FOUND, "执业医生不存在");
        }
        if (!Integer.valueOf(StatusConstants.USER_ACTIVE).equals(user.getStatus())) {
            throw new BizException(BizCode.USER_DISABLED, "该医生账号已被禁用");
        }
    }
}
