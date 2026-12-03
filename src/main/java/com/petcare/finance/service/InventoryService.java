package com.petcare.finance.service;

import com.petcare.common.result.PageResult;
import com.petcare.finance.model.dto.InventorySaveDTO;
import com.petcare.finance.model.dto.StockChangeDTO;
import com.petcare.finance.model.vo.InventoryItemVO;
import com.petcare.finance.model.vo.StockLogVO;

import java.time.LocalDate;

public interface InventoryService {

    InventoryItemVO createItem(InventorySaveDTO dto);

    InventoryItemVO updateItem(Long itemId, InventorySaveDTO dto);

    PageResult<InventoryItemVO> listItems(Integer category, String keyword, Integer status,
                                          boolean lowStockOnly, long pageNum, long pageSize);

    /**
     * 采购入库 / 盘盈调增（changeType = 1 或 3）
     */
    InventoryItemVO stockIn(Long itemId, StockChangeDTO dto, Long operatorId);

    /**
     * 盘亏 / 报损调减（changeType = 4），库存不足时抛 50002
     */
    InventoryItemVO stockAdjust(Long itemId, StockChangeDTO dto, Long operatorId);

    PageResult<StockLogVO> listStockLogs(Long itemId, Integer changeType, LocalDate startDate, LocalDate endDate,
                                         long pageNum, long pageSize);
}
