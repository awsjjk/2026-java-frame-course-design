package com.petcare.boarding.service;

import com.petcare.boarding.model.dto.CageSaveDTO;
import com.petcare.boarding.model.dto.CageStatusDTO;
import com.petcare.boarding.model.vo.CageVO;

import java.time.LocalDate;
import java.util.List;

public interface CageService {

    CageVO createCage(CageSaveDTO req);

    CageVO updateCage(Long cageId, CageSaveDTO req);

    CageVO updateStatus(Long cageId, CageStatusDTO req);

    /**
     * 查询笼位列表。
     *
     * @param includeAll true 为员工视角，返回全部笼位以便消毒、停用、启用；
     *                   false 为业主视角，仅返回可预订且区间无冲突的笼位
     */
    List<CageVO> listAvailable(LocalDate checkInDate, LocalDate checkOutDate,
                               Integer roomType, boolean includeAll);
}
