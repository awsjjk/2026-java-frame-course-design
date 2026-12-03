package com.petcare.finance.service;

import com.petcare.finance.model.dto.ItemSnapshotDTO;

/**
 * 模块 D 暴露给模块 B / C 的库存跨模块契约（DESIGN 第五节，冻结不可改签名）
 */
public interface InventoryFacadeService {

    /**
     * 处方原子扣减库存并写入 stock_log（必须在调用方事务中运行）。
     * <p>
     * 内部使用条件更新 {@code stock_qty >= quantity} 防止超卖；
     * 库存不足抛 BizException(50002)，药品已下架抛 BizException(50003)，
     * 任何异常都会让调用方（病历 + 处方 + 账单）整体事务回滚。
     *
     * @return 扣减后的药品品名与单价快照，供模块 B 写入 prescription_item
     */
    ItemSnapshotDTO deductStockForPrescription(Long itemId, Integer quantity, Long emrId, Long operatorId);
}
