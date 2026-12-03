package com.petcare.finance.service;

import com.petcare.common.result.PageResult;
import com.petcare.finance.model.vo.BillDetailVO;
import com.petcare.finance.model.vo.BillVO;

public interface BillService {

    PageResult<BillVO> listBills(Long ownerId, Integer payStatus, Integer bizType, String keyword,
                                 long pageNum, long pageSize);

    /**
     * 账单详情（含费用明细），宠主只能查看本人账单
     */
    BillDetailVO getBillDetail(Long billId, Long currentUserId, String currentRole);

    /**
     * 支付核销（幂等），寄养账单支付成功后回调模块 C 将订单置为已完成
     */
    BillDetailVO payBill(Long billId, Integer payMethod, Long operatorId, String currentRole);

    /**
     * 作废未支付账单（管理员）
     */
    void voidBill(Long billId);
}
