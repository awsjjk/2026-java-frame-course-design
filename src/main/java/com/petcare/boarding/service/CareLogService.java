package com.petcare.boarding.service;

import com.petcare.boarding.model.dto.CareLogCreateDTO;
import com.petcare.boarding.model.vo.CareLogVO;

import java.util.List;

public interface CareLogService {

    CareLogVO createLog(Long orderId, CareLogCreateDTO req);

    List<CareLogVO> listLogs(Long orderId);
}