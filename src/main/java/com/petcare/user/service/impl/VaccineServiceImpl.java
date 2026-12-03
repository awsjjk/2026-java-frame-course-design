package com.petcare.user.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petcare.common.constant.BizCode;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.constant.StatusConstants;
import com.petcare.common.exception.BizException;
import com.petcare.common.result.PageResult;
import com.petcare.user.mapper.PetProfileMapper;
import com.petcare.user.mapper.PetVaccineRecordMapper;
import com.petcare.user.model.dto.VaccineCreateDTO;
import com.petcare.user.model.entity.PetProfile;
import com.petcare.user.model.entity.PetVaccineRecord;
import com.petcare.user.model.vo.VaccineRecordVO;
import com.petcare.user.service.VaccineService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * 宠物免疫与驱虫记录服务实现类。
 */
@Service
public class VaccineServiceImpl implements VaccineService {

    private static final int ALERT_DAYS = 30;

    private final PetVaccineRecordMapper vaccineRecordMapper;
    private final PetProfileMapper petProfileMapper;

    public VaccineServiceImpl(PetVaccineRecordMapper vaccineRecordMapper, PetProfileMapper petProfileMapper) {
        this.vaccineRecordMapper = vaccineRecordMapper;
        this.petProfileMapper = petProfileMapper;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public VaccineRecordVO createVaccine(VaccineCreateDTO dto, Long operatorId) {
        PetProfile pet = petProfileMapper.selectById(dto.getPetId());
        if (pet == null || !Integer.valueOf(StatusConstants.NOT_DELETED).equals(pet.getIsDeleted())) {
            throw new BizException(BizCode.NOT_FOUND, "宠物档案不存在");
        }
        if (dto.getNextDueDate().isBefore(dto.getVaccinatedDate())) {
            throw new BizException(BizCode.PARAM_ERROR, "下次到期日期不能早于实际接种日期");
        }

        PetVaccineRecord record = new PetVaccineRecord();
        record.setPetId(dto.getPetId());
        record.setVaccineName(dto.getVaccineName().trim());
        record.setVaccineType(dto.getVaccineType());
        record.setVaccinatedDate(dto.getVaccinatedDate());
        record.setNextDueDate(dto.getNextDueDate());
        record.setBatchNo(dto.getBatchNo() == null ? "" : dto.getBatchNo().trim());
        record.setOperatorId(operatorId);
        record.setRemark(dto.getRemark() == null ? "" : dto.getRemark().trim());
        vaccineRecordMapper.insert(record);

        Page<VaccineRecordVO> page = new Page<>(1, 1);
        IPage<VaccineRecordVO> res = vaccineRecordMapper.selectVaccinePage(page, dto.getPetId(), null);
        List<VaccineRecordVO> list = res.getRecords();
        enrichAlertMeta(list);
        return list.isEmpty() ? null : list.get(0);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PageResult<VaccineRecordVO> listVaccines(Long petId, long pageNum, long pageSize, Long currentUserId, String currentRole) {
        Long ownerFilter = RoleCode.OWNER.equals(currentRole) ? currentUserId : null;
        if (petId != null && RoleCode.OWNER.equals(currentRole)) {
            PetProfile pet = petProfileMapper.selectById(petId);
            if (pet == null || !Integer.valueOf(StatusConstants.NOT_DELETED).equals(pet.getIsDeleted())) {
                throw new BizException(BizCode.NOT_FOUND, "宠物档案不存在");
            }
            if (!pet.getOwnerId().equals(currentUserId)) {
                throw new BizException(BizCode.PET_NOT_OWNED, "非本人名下宠物，禁止越权操作");
            }
        }
        Page<VaccineRecordVO> page = new Page<>(pageNum, pageSize);
        IPage<VaccineRecordVO> res = vaccineRecordMapper.selectVaccinePage(page, petId, ownerFilter);
        enrichAlertMeta(res.getRecords());
        return PageResult.of(res);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PageResult<VaccineRecordVO> listAlerts(long pageNum, long pageSize, Long currentUserId, String currentRole) {
        Long ownerFilter = RoleCode.OWNER.equals(currentRole) ? currentUserId : null;
        LocalDate deadline = LocalDate.now().plusDays(ALERT_DAYS);
        Page<VaccineRecordVO> page = new Page<>(pageNum, pageSize);
        IPage<VaccineRecordVO> res = vaccineRecordMapper.selectVaccineAlerts(page, ownerFilter, deadline);
        enrichAlertMeta(res.getRecords());
        return PageResult.of(res);
    }

    private void enrichAlertMeta(List<VaccineRecordVO> records) {
        LocalDate today = LocalDate.now();
        for (VaccineRecordVO vo : records) {
            if (vo.getNextDueDate() != null) {
                long days = ChronoUnit.DAYS.between(today, vo.getNextDueDate());
                vo.setDaysRemaining(days);
                vo.setExpired(days < 0);
            }
        }
    }
}
