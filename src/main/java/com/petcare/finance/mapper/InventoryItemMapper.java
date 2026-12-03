package com.petcare.finance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petcare.finance.model.entity.InventoryItem;
import com.petcare.finance.model.vo.InventoryItemVO;
import org.apache.ibatis.annotations.Param;

public interface InventoryItemMapper extends BaseMapper<InventoryItem> {

    /**
     * 库存分页检索（D02）
     */
    IPage<InventoryItemVO> selectInventoryPage(Page<InventoryItemVO> page,
                                               @Param("category") Integer category,
                                               @Param("keyword") String keyword,
                                               @Param("status") Integer status,
                                               @Param("lowStockOnly") Boolean lowStockOnly);

    InventoryItemVO selectInventoryById(@Param("itemId") Long itemId);

    /**
     * 处方出库原子扣减：stock_qty >= qty 且上架且未删，返回 0 表示失败（防超卖）
     */
    int deductStock(@Param("itemId") Long itemId, @Param("qty") Integer qty);

    /**
     * 入库原子增加（采购 / 盘盈 / 退药回库）
     */
    int increaseStock(@Param("itemId") Long itemId, @Param("qty") Integer qty);

    /**
     * 调减原子减少：stock_qty >= qty 才允许
     */
    int decreaseStock(@Param("itemId") Long itemId, @Param("qty") Integer qty);

    int countLowStock();

    int countBySku(@Param("skuCode") String skuCode);
}
