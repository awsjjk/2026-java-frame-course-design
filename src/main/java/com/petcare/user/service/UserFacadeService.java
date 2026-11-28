package com.petcare.user.service;

import com.petcare.user.model.vo.PetSimpleVO;
import com.petcare.user.model.vo.UserSimpleVO;

public interface UserFacadeService {

    /**
     * 根据用户ID查询基础信息（脱敏，不含密码），不存在返回 null
     */
    UserSimpleVO getUserSimpleById(Long userId);

    /**
     * 校验指定宠物是否存在且归属于指定宠主，不通过则直接抛出 BizException(20004)
     */
    PetSimpleVO verifyPetOwnership(Long petId, Long ownerId);

    /**
     * 校验指定用户是否为状态正常的执业医生，不通过抛出 BizException
     */
    void verifyActiveDoctor(Long doctorId);
}
