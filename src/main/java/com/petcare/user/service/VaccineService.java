package com.petcare.user.service;

import com.petcare.common.result.PageResult;
import com.petcare.user.model.dto.VaccineCreateDTO;
import com.petcare.user.model.vo.VaccineRecordVO;

public interface VaccineService {

    VaccineRecordVO createVaccine(VaccineCreateDTO dto, Long operatorId);

    PageResult<VaccineRecordVO> listVaccines(Long petId, long pageNum, long pageSize, Long currentUserId, String currentRole);

    PageResult<VaccineRecordVO> listAlerts(long pageNum, long pageSize, Long currentUserId, String currentRole);
}
