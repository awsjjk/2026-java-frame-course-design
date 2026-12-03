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

    List<CageVO> listAvailable(LocalDate checkInDate, LocalDate checkOutDate, Integer roomType);
}