package com.petcare.boarding.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.petcare.boarding.constant.BoardingConstants;
import com.petcare.boarding.mapper.BoardingCageMapper;
import com.petcare.boarding.model.dto.CageSaveDTO;
import com.petcare.boarding.model.dto.CageStatusDTO;
import com.petcare.boarding.model.entity.BoardingCage;
import com.petcare.boarding.model.vo.CageVO;
import com.petcare.boarding.service.CageService;
import com.petcare.common.constant.BizCode;
import com.petcare.common.exception.BizException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class CageServiceImpl implements CageService {

    private final BoardingCageMapper cageMapper;

    public CageServiceImpl(BoardingCageMapper cageMapper) {
        this.cageMapper = cageMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CageVO createCage(CageSaveDTO req) {
        long duplicated = cageMapper.selectCount(new LambdaQueryWrapper<BoardingCage>()
                .eq(BoardingCage::getCageCode, req.getCageCode().trim())
                .eq(BoardingCage::getIsDeleted, 0));
        if (duplicated > 0) {
            throw new BizException(BizCode.CONFLICT, "笼位编号 " + req.getCageCode() + " 已存在");
        }

        BoardingCage cage = new BoardingCage();
        cage.setCageCode(req.getCageCode().trim());
        cage.setRoomType(req.getRoomType());
        cage.setSuitableSpecies(req.getSuitableSpecies().trim());
        cage.setDailyPrice(req.getDailyPrice());
        cage.setStatus(BoardingConstants.CAGE_AVAILABLE);
        cage.setDescription(req.getDescription() == null ? "" : req.getDescription().trim());
        cage.setIsDeleted(0);
        cageMapper.insert(cage);
        return cageMapper.selectCageVoById(cage.getCageId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CageVO updateCage(Long cageId, CageSaveDTO req) {
        BoardingCage exist = requireCage(cageId);

        long duplicated = cageMapper.selectCount(new LambdaQueryWrapper<BoardingCage>()
                .eq(BoardingCage::getCageCode, req.getCageCode().trim())
                .eq(BoardingCage::getIsDeleted, 0)
                .ne(BoardingCage::getCageId, cageId));
        if (duplicated > 0) {
            throw new BizException(BizCode.CONFLICT, "笼位编号 " + req.getCageCode() + " 已被其他笼位占用");
        }

        exist.setCageCode(req.getCageCode().trim());
        exist.setRoomType(req.getRoomType());
        exist.setSuitableSpecies(req.getSuitableSpecies().trim());
        exist.setDailyPrice(req.getDailyPrice());
        exist.setDescription(req.getDescription() == null ? "" : req.getDescription().trim());
        cageMapper.updateById(exist);
        return cageMapper.selectCageVoById(cageId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CageVO updateStatus(Long cageId, CageStatusDTO req) {
        BoardingCage exist = requireCage(cageId);
        if (exist.getStatus() != null && exist.getStatus() == BoardingConstants.CAGE_OCCUPIED) {
            throw new BizException(BizCode.BOARDING_STATUS_INVALID,
                    "笼位正在入住中，请先办理退房再调整状态");
        }
        if (req.getStatus() == BoardingConstants.CAGE_OCCUPIED) {
            throw new BizException(BizCode.BOARDING_STATUS_INVALID,
                    "入住中状态由入住流程自动流转，不能手工设置");
        }
        exist.setStatus(req.getStatus());
        cageMapper.updateById(exist);
        return cageMapper.selectCageVoById(cageId);
    }

    @Override
    public List<CageVO> listAvailable(LocalDate checkInDate, LocalDate checkOutDate,
                                      Integer roomType, boolean includeAll) {
        LocalDate in = checkInDate == null ? LocalDate.now() : checkInDate;
        LocalDate out = checkOutDate == null ? in.plusDays(1) : checkOutDate;
        if (!out.isAfter(in)) {
            throw new BizException(BizCode.BOARDING_DATE_INVALID, "离店日期必须晚于入住日期");
        }
        return cageMapper.selectAvailable(in, out, roomType, includeAll);
    }

    private BoardingCage requireCage(Long cageId) {
        if (cageId == null) {
            throw new BizException(BizCode.PARAM_ERROR, "笼位ID不能为空");
        }
        BoardingCage cage = cageMapper.selectById(cageId);
        if (cage == null || (cage.getIsDeleted() != null && cage.getIsDeleted() != 0)) {
            throw new BizException(BizCode.NOT_FOUND, "笼位不存在");
        }
        return cage;
    }
}
