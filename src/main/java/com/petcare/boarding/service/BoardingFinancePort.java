package com.petcare.boarding.service;

import com.petcare.boarding.model.dto.BoardingBillRequest;

/**
 * 模块C 对模块D 账单能力的出站端口。
 *
 * <p>模块C 不直接依赖 finance 包，避免两个分支合并时的编译顺序问题。
 * 模块D 合并进主干后，只需提供一个实现本接口的 Bean（内部转调 BillFacadeService），
 * 寄养退房即会自动生成账单；未接入时退房仍然完成，仅在日志中告警。</p>
 */
public interface BoardingFinancePort {

    /**
     * 生成寄养结算账单，返回账单主键。
     */
    Long createBoardingBill(BoardingBillRequest request);
}