package com.petcare.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petcare.user.model.entity.PetVaccineRecord;
import com.petcare.user.model.vo.VaccineRecordVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;

public interface PetVaccineRecordMapper extends BaseMapper<PetVaccineRecord> {

    IPage<VaccineRecordVO> selectVaccinePage(Page<VaccineRecordVO> page,
                                             @Param("petId") Long petId,
                                             @Param("ownerId") Long ownerId);

    IPage<VaccineRecordVO> selectVaccineAlerts(Page<VaccineRecordVO> page,
                                               @Param("ownerId") Long ownerId,
                                               @Param("deadlineDate") LocalDate deadlineDate);
}
