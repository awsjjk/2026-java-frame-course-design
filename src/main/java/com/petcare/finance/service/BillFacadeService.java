package com.petcare.finance.service;

import com.petcare.finance.model.dto.BillCreateRequest;
import com.petcare.finance.model.dto.BillCreateResultDTO;

/**
 * 模块 D 暴露给模块 B / C 的账单跨模块契约（DESIGN 第五节，冻结不可改签名）
 */
public interface BillFacadeService {

    /**
     * 统一生成待支付账单及明细（门诊 bizType=1 / 寄养 bizType=2）。
     * <p>
     * 依赖 {@code bill_order} 的 {@code uk_biz_source(biz_type, biz_id)} 唯一约束做幂等保护，
     * 同一业务单据重复生单会抛 BizException(50005)。
     *
     * @return 生成的账单ID、账单编号与应付总金额
     */
    BillCreateResultDTO createBill(BillCreateRequest request);
}
