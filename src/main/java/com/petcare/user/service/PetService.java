package com.petcare.user.service;

import com.petcare.common.result.PageResult;
import com.petcare.user.model.dto.PetSaveDTO;
import com.petcare.user.model.vo.PetSimpleVO;

public interface PetService {

    PetSimpleVO createPet(PetSaveDTO dto, Long currentUserId, String currentRole);

    PageResult<PetSimpleVO> listPets(String keyword, long pageNum, long pageSize, Long currentUserId, String currentRole);

    PetSimpleVO updatePet(Long petId, PetSaveDTO dto, Long currentUserId, String currentRole);

    void deletePet(Long petId, Long currentUserId, String currentRole);
}
