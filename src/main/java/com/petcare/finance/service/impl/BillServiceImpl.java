package com.petcare.finance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petcare.boarding.service.BoardingCallbackService;
import com.petcare.common.constant.BizCode;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.exception.BizException;
import com.petcare.common.result.PageResult;
import com.petcare.common.util.OrderNoUtil;
import com.petcare.finance.mapper.BillDetailMapper;
import com.petcare.finance.mapper.BillOrderMapper;
import com.petcare.finance.model.dto.BillCreateRequest;
import com.petcare.finance.model.dto.BillCreateResultDTO;
import com.petcare.finance.model.dto.BillItemDTO;
import com.petcare.finance.model.entity.BillDetail;
import com.petcare.finance.model.entity.BillOrder;
import com.petcare.finance.model.vo.BillDetailVO;
import com.petcare.finance.model.vo.BillVO;
import com.petcare.finance.service.BillFacadeService;
import com.petcare.finance.service.BillService;
import com.petcare.user.service.UserFacadeService;
import org.apache.log4j.Logger;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
public class BillServiceImpl implements BillService, BillFacadeService {

    private static final Logger LOG = Logger.getLogger(BillServiceImpl.class);

    private static final int BIZ_TYPE_CLINIC = 1;
    private static final int BIZ_TYPE_BOARDING = 2;
    private static final int PAY_STATUS_UNPAID = 0;

    private final BillOrderMapper billOrderMapper;
    private final BillDetailMapper billDetailMapper;
    private final UserFacadeService userFacadeService;
    /**
     * 模块 C 的实现合并前可能不存在，使用 ObjectProvider 可选注入，避免启动失败
     */
    private final ObjectProvider<BoardingCallbackService> boardingCallbackProvider;

    public BillServiceImpl(BillOrderMapper billOrderMapper,
                           BillDetailMapper billDetailMapper,
                           UserFacadeService userFacadeService,
                           ObjectProvider<BoardingCallbackService> boardingCallbackProvider) {
        this.billOrderMapper = billOrderMapper;
        this.billDetailMapper = billDetailMapper;
        this.userFacadeService = userFacadeService;
        this.boardingCallbackProvider = boardingCallbackProvider;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BillCreateResultDTO createBill(BillCreateRequest request) {
        validateCreateRequest(request);
        if (userFacadeService.getUserSimpleById(request.getOwnerId()) == null) {
            throw new BizException(BizCode.NOT_FOUND, "付款宠主不存在");
        }

        // 幂等保护：bizType + bizId 唯一，重复生单直接拦截，避免重复收费
        if (existsBizSource(request)) {
            throw new BizException(BizCode.BILL_ALREADY_EXISTS, "该业务单据已生成账单（幂等拦截）");
        }

        List<BillDetail> details = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (BillItemDTO item : request.getItems()) {
            validateBillItem(item);
            BigDecimal unitPrice = item.getUnitPrice().setScale(2, RoundingMode.HALF_UP);
            BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(item.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            BillDetail detail = new BillDetail();
            detail.setItemId(item.getItemId());
            detail.setFeeName(item.getFeeName().trim());
            detail.setUnitPrice(unitPrice);
            detail.setQuantity(item.getQuantity());
            detail.setSubtotalAmount(subtotal);
            details.add(detail);
            totalAmount = totalAmount.add(subtotal);
        }

        BillOrder bill = new BillOrder();
        bill.setBillNo(OrderNoUtil.nextNo("BL"));
        bill.setOwnerId(request.getOwnerId());
        bill.setBizType(request.getBizType());
        bill.setBizId(request.getBizId());
        bill.setTotalAmount(totalAmount.setScale(2, RoundingMode.HALF_UP));
        bill.setPayStatus(PAY_STATUS_UNPAID);
        bill.setPayMethod(0);

        try {
            billOrderMapper.insert(bill);
        } catch (DuplicateKeyException ex) {
            // 并发下由唯一索引兜底：区分「业务单据重复生单」与极小概率的账单号碰撞
            if (existsBizSource(request)) {
                throw new BizException(BizCode.BILL_ALREADY_EXISTS, "该业务单据已生成账单（幂等拦截）");
            }
            throw new BizException(BizCode.CONFLICT, "账单编号生成冲突，请重试");
        }

        for (BillDetail detail : details) {
            detail.setBillId(bill.getBillId());
        }
        billDetailMapper.insertBatch(details);

        return new BillCreateResultDTO(bill.getBillId(), bill.getBillNo(), bill.getTotalAmount());
    }

    @Override
    public PageResult<BillVO> listBills(Long ownerId, Integer payStatus, Integer bizType, String keyword,
                                        long pageNum, long pageSize) {
        Page<BillVO> page = new Page<>(pageNum < 1 ? 1 : pageNum, normalizePageSize(pageSize));
        IPage<BillVO> result = billOrderMapper.selectBillPage(page, ownerId, payStatus, bizType, trimToNull(keyword));
        return PageResult.of(result);
    }

    @Override
    public BillDetailVO getBillDetail(Long billId, Long currentUserId, String currentRole) {
        BillDetailVO detail = billId == null ? null : billOrderMapper.selectBillDetail(billId);
        if (detail == null) {
            throw new BizException(BizCode.NOT_FOUND, "账单不存在");
        }
        assertOwnerVisible(detail.getOwnerId(), currentUserId, currentRole);
        return detail;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BillDetailVO payBill(Long billId, Integer payMethod, Long operatorId, String currentRole) {
        if (payMethod == null || payMethod < 1 || payMethod > 4) {
            throw new BizException(BizCode.PARAM_ERROR, "支付方式枚举非法");
        }
        BillOrder bill = billId == null ? null : billOrderMapper.selectById(billId);
        if (bill == null) {
            throw new BizException(BizCode.NOT_FOUND, "账单不存在");
        }
        assertOwnerVisible(bill.getOwnerId(), operatorId, currentRole);

        // 幂等核销：只有 pay_status=0 才允许更新，影响行数为 0 说明已支付或已作废
        if (billOrderMapper.markPaid(billId, payMethod, operatorId) == 0) {
            throw new BizException(BizCode.BILL_STATUS_INVALID, "账单已支付或已作废，禁止重复支付");
        }

        if (Integer.valueOf(BIZ_TYPE_BOARDING).equals(bill.getBizType())) {
            BoardingCallbackService callback = boardingCallbackProvider.getIfAvailable();
            if (callback == null) {
                LOG.warn("寄养账单#" + billId + " 支付成功，但模块 C 的 BoardingCallbackService 尚未部署，"
                        + "跳过寄养订单#" + bill.getBizId() + " 完成回调");
            } else {
                callback.markOrderCompleted(bill.getBizId());
            }
        }
        return getBillDetail(billId, operatorId, currentRole);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void voidBill(Long billId) {
        BillOrder bill = billId == null ? null : billOrderMapper.selectById(billId);
        if (bill == null) {
            throw new BizException(BizCode.NOT_FOUND, "账单不存在");
        }
        if (billOrderMapper.voidBill(billId) == 0) {
            throw new BizException(BizCode.BILL_STATUS_INVALID, "账单已支付或已作废，禁止作废");
        }
    }

    private boolean existsBizSource(BillCreateRequest request) {
        return billOrderMapper.selectCount(new LambdaQueryWrapper<BillOrder>()
                .eq(BillOrder::getBizType, request.getBizType())
                .eq(BillOrder::getBizId, request.getBizId())) > 0;
    }

    private void validateCreateRequest(BillCreateRequest request) {
        if (request == null) {
            throw new BizException(BizCode.PARAM_ERROR, "账单入参不能为空");
        }
        if (request.getOwnerId() == null) {
            throw new BizException(BizCode.PARAM_ERROR, "付款宠主不能为空");
        }
        if (request.getBizType() == null
                || (request.getBizType() != BIZ_TYPE_CLINIC && request.getBizType() != BIZ_TYPE_BOARDING)) {
            throw new BizException(BizCode.PARAM_ERROR, "账单业务来源枚举非法");
        }
        if (request.getBizId() == null || request.getBizId() <= 0) {
            throw new BizException(BizCode.PARAM_ERROR, "业务单据ID非法");
        }
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new BizException(BizCode.PARAM_ERROR, "账单费用明细不能为空");
        }
    }

    private void validateBillItem(BillItemDTO item) {
        if (item == null) {
            throw new BizException(BizCode.PARAM_ERROR, "账单费用项不能为空");
        }
        if (item.getFeeName() == null || item.getFeeName().trim().isEmpty()) {
            throw new BizException(BizCode.PARAM_ERROR, "费用项名称不能为空");
        }
        if (item.getUnitPrice() == null || item.getUnitPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException(BizCode.PARAM_ERROR, "费用项单价不能为负数");
        }
        if (item.getQuantity() == null || item.getQuantity() <= 0) {
            throw new BizException(BizCode.PARAM_ERROR, "费用项数量必须大于0");
        }
    }

    private void assertOwnerVisible(Long ownerId, Long currentUserId, String currentRole) {
        if (RoleCode.OWNER.equals(currentRole) && !ownerId.equals(currentUserId)) {
            throw new BizException(BizCode.FORBIDDEN, "无权访问他人账单");
        }
    }

    private long normalizePageSize(long pageSize) {
        if (pageSize < 1) {
            return 10;
        }
        return Math.min(pageSize, 100);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
