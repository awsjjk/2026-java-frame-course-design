package com.petcare.boarding.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petcare.boarding.constant.BoardingConstants;
import com.petcare.boarding.mapper.BoardingCageMapper;
import com.petcare.boarding.mapper.BoardingOrderMapper;
import com.petcare.boarding.model.dto.BoardingBillRequest;
import com.petcare.boarding.model.dto.BoardingCheckOutDTO;
import com.petcare.boarding.model.dto.BoardingOrderCreateDTO;
import com.petcare.boarding.model.entity.BoardingCage;
import com.petcare.boarding.model.entity.BoardingOrder;
import com.petcare.boarding.model.vo.BoardingOrderVO;
import com.petcare.boarding.service.BoardingFinancePort;
import com.petcare.boarding.service.BoardingOrderService;
import com.petcare.common.constant.BizCode;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.context.UserContext;
import com.petcare.common.exception.BizException;
import com.petcare.common.util.OrderNoUtil;
import com.petcare.user.service.UserFacadeService;
import org.apache.log4j.Logger;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Service
public class BoardingOrderServiceImpl implements BoardingOrderService {

    private static final Logger log = Logger.getLogger(BoardingOrderServiceImpl.class);

    private final BoardingOrderMapper orderMapper;
    private final BoardingCageMapper cageMapper;
    private final UserFacadeService userFacade;
    private final ObjectProvider<BoardingFinancePort> financePort;

    public BoardingOrderServiceImpl(BoardingOrderMapper orderMapper,
                                    BoardingCageMapper cageMapper,
                                    UserFacadeService userFacade,
                                    ObjectProvider<BoardingFinancePort> financePort) {
        this.orderMapper = orderMapper;
        this.cageMapper = cageMapper;
        this.userFacade = userFacade;
        this.financePort = financePort;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BoardingOrderVO createOrder(BoardingOrderCreateDTO req) {
        LocalDate checkIn = req.getCheckInDate();
        LocalDate checkOut = req.getCheckOutDate();
        if (checkIn.isBefore(LocalDate.now())) {
            throw new BizException(BizCode.BOARDING_DATE_INVALID, "入住日期不能早于今天");
        }
        if (!checkOut.isAfter(checkIn)) {
            throw new BizException(BizCode.BOARDING_DATE_INVALID, "离店日期必须晚于入住日期");
        }

        Long ownerId = resolveOwnerId(req.getOwnerId(), req.getPetId());
        userFacade.verifyPetOwnership(req.getPetId(), ownerId);

        BoardingCage cage = cageMapper.selectForUpdate(req.getCageId());
        if (cage == null) {
            throw new BizException(BizCode.NOT_FOUND, "笼位不存在");
        }
        if (cage.getStatus() == null || cage.getStatus() != BoardingConstants.CAGE_AVAILABLE) {
            throw new BizException(BizCode.CAGE_UNAVAILABLE, "笼位当前不可预订，请重新选择");
        }
        if (cageMapper.countDateConflict(req.getCageId(), checkIn, checkOut) > 0) {
            throw new BizException(BizCode.CAGE_UNAVAILABLE,
                    "笼位 " + cage.getCageCode() + " 在所选日期区间已被预订");
        }

        long days = ChronoUnit.DAYS.between(checkIn, checkOut);
        BigDecimal amount = cage.getDailyPrice().multiply(BigDecimal.valueOf(days));

        BoardingOrder order = new BoardingOrder();
        order.setOrderNo(OrderNoUtil.nextNo(BoardingConstants.ORDER_NO_PREFIX));
        order.setCageId(cage.getCageId());
        order.setPetId(req.getPetId());
        order.setOwnerId(ownerId);
        order.setCheckInDate(checkIn);
        order.setCheckOutDate(checkOut);
        order.setDailyPriceSnapshot(cage.getDailyPrice());
        order.setEstimatedAmount(amount);
        order.setStatus(BoardingConstants.ORDER_PENDING_CHECKIN);
        order.setSpecialNote(req.getSpecialNote() == null ? "" : req.getSpecialNote().trim());
        orderMapper.insert(order);
        return orderMapper.selectOrderVoById(order.getOrderId());
    }

    @Override
    public IPage<BoardingOrderVO> pageOrders(Integer pageNum, Integer pageSize, Integer status, String keyword) {
        Page<BoardingOrderVO> page = new Page<>(pageNum == null || pageNum < 1 ? 1 : pageNum,
                pageSize == null || pageSize < 1 ? 10 : pageSize);
        Long ownerId = RoleCode.OWNER.equals(UserContext.getRoleCode()) ? UserContext.getUserId() : null;
        String trimmed = keyword == null || keyword.trim().isEmpty() ? null : keyword.trim();
        return orderMapper.selectOrderPage(page, ownerId, status, trimmed);
    }

    @Override
    public BoardingOrderVO getOrder(Long orderId) {
        BoardingOrderVO vo = orderMapper.selectOrderVoById(orderId);
        if (vo == null) {
            throw new BizException(BizCode.NOT_FOUND, "寄养订单不存在");
        }
        if (RoleCode.OWNER.equals(UserContext.getRoleCode())
                && !UserContext.getUserId().equals(vo.getOwnerId())) {
            throw new BizException(BizCode.FORBIDDEN, "不能查看他人的寄养订单");
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long orderId) {
        BoardingOrder order = requireOrder(orderId);
        if (RoleCode.OWNER.equals(UserContext.getRoleCode())
                && !UserContext.getUserId().equals(order.getOwnerId())) {
            throw new BizException(BizCode.FORBIDDEN, "只能取消自己的寄养预约");
        }
        if (order.getStatus() != BoardingConstants.ORDER_PENDING_CHECKIN) {
            throw new BizException(BizCode.BOARDING_STATUS_INVALID, "仅待入住的订单可以取消");
        }
        order.setStatus(BoardingConstants.ORDER_CANCELLED);
        orderMapper.updateById(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BoardingOrderVO checkIn(Long orderId) {
        BoardingOrder order = requireOrder(orderId);
        if (order.getStatus() != BoardingConstants.ORDER_PENDING_CHECKIN) {
            throw new BizException(BizCode.BOARDING_STATUS_INVALID, "仅待入住的订单可以办理入住");
        }
        BoardingCage cage = cageMapper.selectById(order.getCageId());
        if (cage == null || cage.getStatus() == null
                || cage.getStatus() == BoardingConstants.CAGE_DISABLED) {
            throw new BizException(BizCode.CAGE_UNAVAILABLE, "笼位不可用，无法办理入住");
        }
        if (cage.getStatus() != BoardingConstants.CAGE_AVAILABLE) {
            throw new BizException(BizCode.CAGE_UNAVAILABLE, "笼位已被占用或待消毒，请先检查笼位状态");
        }

        order.setStatus(BoardingConstants.ORDER_CHECKED_IN);
        orderMapper.updateById(order);

        cage.setStatus(BoardingConstants.CAGE_OCCUPIED);
        cageMapper.updateById(cage);
        return orderMapper.selectOrderVoById(orderId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BoardingOrderVO checkOut(Long orderId, BoardingCheckOutDTO req) {
        BoardingOrder order = requireOrder(orderId);
        if (order.getStatus() != BoardingConstants.ORDER_CHECKED_IN) {
            throw new BizException(BizCode.BOARDING_STATUS_INVALID, "仅寄养中的订单可以办理退房");
        }

        LocalDate actual = req == null || req.getActualCheckoutDate() == null
                ? LocalDate.now() : req.getActualCheckoutDate();
        if (actual.isBefore(order.getCheckInDate())) {
            throw new BizException(BizCode.BOARDING_DATE_INVALID, "退房日期不能早于入住日期");
        }

        long actualDays = Math.max(1L, ChronoUnit.DAYS.between(order.getCheckInDate(), actual));
        BigDecimal actualAmount = order.getDailyPriceSnapshot().multiply(BigDecimal.valueOf(actualDays));

        order.setActualCheckoutDate(actual);
        order.setActualAmount(actualAmount);
        order.setStatus(BoardingConstants.ORDER_PENDING_SETTLE);
        orderMapper.updateById(order);

        BoardingCage cage = cageMapper.selectById(order.getCageId());
        if (cage != null) {
            cage.setStatus(BoardingConstants.CAGE_TO_DISINFECT);
            cageMapper.updateById(cage);
        }

        createBillQuietly(order);
        return orderMapper.selectOrderVoById(orderId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markOrderCompleted(Long orderId) {
        if (orderId == null) {
            return;
        }
        BoardingOrder order = orderMapper.selectById(orderId);
        if (order == null || order.getStatus() == null) {
            return;
        }
        if (order.getStatus() == BoardingConstants.ORDER_PENDING_SETTLE) {
            order.setStatus(BoardingConstants.ORDER_COMPLETED);
            orderMapper.updateById(order);
        }
    }

    private void createBillQuietly(BoardingOrder order) {
        BoardingFinancePort port = financePort.getIfAvailable();
        if (port == null) {
            log.warn("账单服务尚未接入，寄养订单 " + order.getOrderNo() + " 已置为待结算，本次未生成账单");
            return;
        }
        BoardingBillRequest request = new BoardingBillRequest();
        request.setOwnerId(order.getOwnerId());
        request.setOrderId(order.getOrderId());
        request.setOrderNo(order.getOrderNo());
        request.setItemName("寄养服务-" + order.getOrderNo());
        request.setItemAmount(order.getActualAmount());
        port.createBoardingBill(request);
    }

    /**
     * 判定订单归属宠主：宠主自助下单取当前登录用户，前台代下单优先取入参，
     * 未显式提供时按宠物档案归属自动解析，最终仍由用户模块做归属校验。
     */
    private Long resolveOwnerId(Long requestOwnerId, Long petId) {
        if (RoleCode.OWNER.equals(UserContext.getRoleCode())) {
            return UserContext.getUserId();
        }
        if (requestOwnerId != null) {
            return requestOwnerId;
        }
        Long resolved = orderMapper.selectPetOwnerId(petId);
        if (resolved == null) {
            throw new BizException(BizCode.NOT_FOUND, "宠物档案不存在或已删除，无法确认归属宠主");
        }
        return resolved;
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
