package com.petcare.boarding.service.impl;

import com.petcare.boarding.constant.BoardingConstants;
import com.petcare.boarding.mapper.BoardingCareLogMapper;
import com.petcare.boarding.mapper.BoardingOrderMapper;
import com.petcare.boarding.model.dto.CareLogCreateDTO;
import com.petcare.boarding.model.entity.BoardingCareLog;
import com.petcare.boarding.model.entity.BoardingOrder;
import com.petcare.boarding.model.vo.CareLogVO;
import com.petcare.boarding.service.CareLogService;
import com.petcare.common.constant.BizCode;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.context.UserContext;
import com.petcare.common.exception.BizException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CareLogServiceImpl implements CareLogService {

    private final BoardingCareLogMapper careLogMapper;
    private final BoardingOrderMapper orderMapper;

    public CareLogServiceImpl(BoardingCareLogMapper careLogMapper, BoardingOrderMapper orderMapper) {
        this.careLogMapper = careLogMapper;
        this.orderMapper = orderMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CareLogVO createLog(Long orderId, CareLogCreateDTO req) {
        BoardingOrder order = requireOrder(orderId);
        if (order.getStatus() != BoardingConstants.ORDER_CHECKED_IN) {
            throw new BizException(BizCode.BOARDING_STATUS_INVALID, "仅寄养中的订单可以填写照护日志");
        }

        BoardingCareLog log = new BoardingCareLog();
        log.setOrderId(orderId);
        log.setCaretakerId(UserContext.getUserId());
        log.setLogDate(req.getLogDate());
        log.setAppetiteStatus(req.getAppetiteStatus());
        log.setStoolStatus(req.getStoolStatus());
        log.setActivityNote(req.getActivityNote().trim());
        log.setPhotoUrl(req.getPhotoUrl() == null ? "" : req.getPhotoUrl().trim());
        careLogMapper.insert(log);

        CareLogVO vo = new CareLogVO();
        vo.setLogId(log.getLogId());
        vo.setOrderId(orderId);
        vo.setCaretakerId(log.getCaretakerId());
        vo.setLogDate(log.getLogDate());
        vo.setAppetiteStatus(log.getAppetiteStatus());
        vo.setStoolStatus(log.getStoolStatus());
        vo.setActivityNote(log.getActivityNote());
        vo.setPhotoUrl(log.getPhotoUrl());
        return vo;
    }

    @Override
    public List<CareLogVO> listLogs(Long orderId) {
        BoardingOrder order = requireOrder(orderId);
        if (RoleCode.OWNER.equals(UserContext.getRoleCode())
                && !UserContext.getUserId().equals(order.getOwnerId())) {
            throw new BizException(BizCode.FORBIDDEN, "不能查看他人的照护日志");
        }
        return careLogMapper.selectLogsByOrderId(orderId);
    }

    private BoardingOrder requireOrder(Long orderId) {
        if (orderId == null) {
            throw new BizException(BizCode.PARAM_ERROR, "订单ID不能为空");
        }
        BoardingOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BizException(BizCode.NOT_FOUND, "寄养订单不存在");
        }
        return order;
    }
}
