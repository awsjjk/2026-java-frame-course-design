package com.petcare.boarding.service.impl;

import com.petcare.boarding.model.dto.BoardingBillRequest;
import com.petcare.boarding.service.BoardingFinancePort;
import com.petcare.finance.model.dto.BillCreateRequest;
import com.petcare.finance.model.dto.BillCreateResultDTO;
import com.petcare.finance.model.dto.BillItemDTO;
import com.petcare.finance.service.BillFacadeService;
import org.springframework.stereotype.Component;

import java.util.Collections;

/**
 * {@link BoardingFinancePort} 的正式实现：把寄养退房单据转成模块 D 的统一账单入参。
 *
 * <p>模块 D 合并进主干后本 Bean 生效，退房会自动生成待支付账单；
 * 若未来拆包部署或 D 被摘除，删掉本类即可退回到"仅置待结算、日志告警"的降级路径。</p>
 */
@Component
public class BoardingFinanceAdapter implements BoardingFinancePort {

    /**
     * 账单业务来源：2 宠物寄养，bizId 取 boarding_order.order_id。
     */
    private static final int BIZ_TYPE_BOARDING = 2;

    private final BillFacadeService billFacadeService;

    public BoardingFinanceAdapter(BillFacadeService billFacadeService) {
        this.billFacadeService = billFacadeService;
    }

    @Override
    public Long createBoardingBill(BoardingBillRequest request) {
        BillCreateRequest billRequest = new BillCreateRequest();
        billRequest.setOwnerId(request.getOwnerId());
        billRequest.setBizType(BIZ_TYPE_BOARDING);
        billRequest.setBizId(request.getOrderId());
        billRequest.setItems(Collections.singletonList(
                new BillItemDTO(null, request.getItemName(), request.getItemAmount(), 1)));

        BillCreateResultDTO created = billFacadeService.createBill(billRequest);
        return created == null ? null : created.getBillId();
    }
}
