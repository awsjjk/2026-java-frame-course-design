package com.petcare.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petcare.user.model.entity.PetProfile;
import com.petcare.user.model.vo.PetSimpleVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 宠物档案 Mapper。
 */
public interface PetProfileMapper extends BaseMapper<PetProfile> {

    PetSimpleVO selectPetSimpleById(@Param("petId") Long petId);

    IPage<PetSimpleVO> selectPetPage(Page<PetSimpleVO> page,
                                     @Param("ownerId") Long ownerId,
                                     @Param("species") String species,
                                     @Param("keyword") String keyword,
                                     @Param("sortBy") String sortBy,
                                     @Param("sortOrder") String sortOrder);

    List<Map<String, Object>> countPetsGroupBySpecies();
}
