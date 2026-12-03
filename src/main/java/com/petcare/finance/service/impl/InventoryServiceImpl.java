package com.petcare.finance.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petcare.common.constant.BizCode;
import com.petcare.common.constant.StatusConstants;
import com.petcare.common.exception.BizException;
import com.petcare.common.result.PageResult;
import com.petcare.finance.mapper.InventoryItemMapper;
import com.petcare.finance.mapper.StockLogMapper;
import com.petcare.finance.model.dto.InventorySaveDTO;
import com.petcare.finance.model.dto.ItemSnapshotDTO;
import com.petcare.finance.model.dto.StockChangeDTO;
import com.petcare.finance.model.entity.InventoryItem;
import com.petcare.finance.model.entity.StockLog;
import com.petcare.finance.model.vo.InventoryItemVO;
import com.petcare.finance.model.vo.StockLogVO;
import com.petcare.finance.service.InventoryFacadeService;
import com.petcare.finance.service.InventoryService;
import com.petcare.user.service.UserFacadeService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

@Service
public class InventoryServiceImpl implements InventoryService, InventoryFacadeService {

    private static final int DEFAULT_WARNING_THRESHOLD = 10;
    private static final int STATUS_ON_SHELF = 1;
    private static final int CHANGE_TYPE_PURCHASE_IN = 1;
    private static final int CHANGE_TYPE_PRESCRIPTION_OUT = 2;
    private static final int CHANGE_TYPE_GAIN = 3;
    private static final int CHANGE_TYPE_LOSS = 4;

    private static final String REF_PURCHASE = "PURCHASE";
    private static final String REF_ADJUST = "ADJUST";
    private static final String REF_EMR = "EMR";

    private final InventoryItemMapper inventoryItemMapper;
    private final StockLogMapper stockLogMapper;
    private final UserFacadeService userFacadeService;

    public InventoryServiceImpl(InventoryItemMapper inventoryItemMapper,
                                StockLogMapper stockLogMapper,
                                UserFacadeService userFacadeService) {
        this.inventoryItemMapper = inventoryItemMapper;
        this.stockLogMapper = stockLogMapper;
        this.userFacadeService = userFacadeService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public InventoryItemVO createItem(InventorySaveDTO dto) {
        String skuCode = requireText(dto.getSkuCode(), "SKU 编码不能为空");
        String itemName = requireText(dto.getItemName(), "品名不能为空");
        String unit = requireText(dto.getUnit(), "计量单位不能为空");
        if (dto.getCategory() == null) {
            throw new BizException(BizCode.PARAM_ERROR, "分类不能为空");
        }
        if (dto.getUnitPrice() == null) {
            throw new BizException(BizCode.PARAM_ERROR, "单价不能为空");
        }
        if (inventoryItemMapper.countBySku(skuCode) > 0) {
            throw new BizException(BizCode.SKU_ALREADY_EXISTS, "SKU 编码已存在");
        }

        InventoryItem item = new InventoryItem();
        item.setSkuCode(skuCode);
        item.setItemName(itemName);
        item.setCategory(dto.getCategory());
        item.setSpec(dto.getSpec() == null ? "" : dto.getSpec().trim());
        item.setUnit(unit);
        item.setUnitPrice(dto.getUnitPrice().setScale(2, RoundingMode.HALF_UP));
        item.setWarningThreshold(dto.getWarningThreshold() == null
                ? DEFAULT_WARNING_THRESHOLD : dto.getWarningThreshold());
        item.setStatus(dto.getStatus() == null ? STATUS_ON_SHELF : dto.getStatus());
        item.setStockQty(0);
        item.setIsDeleted(StatusConstants.NOT_DELETED);
        item.setVersion(0);
        try {
            inventoryItemMapper.insert(item);
        } catch (DuplicateKeyException ex) {
            // 并发建档时依赖 uk_sku_code 唯一索引兜底
            throw new BizException(BizCode.SKU_ALREADY_EXISTS, "SKU 编码已存在");
        }
        return requireItemVO(item.getItemId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public InventoryItemVO updateItem(Long itemId, InventorySaveDTO dto) {
        requireItemEntity(itemId);
        // 只更新主数据，库存数量与 version 必须走入库/调减接口，避免直接改库存
        InventoryItem update = new InventoryItem();
        update.setItemId(itemId);
        boolean changed = false;

        if (dto.getItemName() != null) {
            update.setItemName(requireText(dto.getItemName(), "品名不能为空"));
            changed = true;
        }
        if (dto.getCategory() != null) {
            update.setCategory(dto.getCategory());
            changed = true;
        }
        if (dto.getSpec() != null) {
            update.setSpec(dto.getSpec().trim());
            changed = true;
        }
        if (dto.getUnit() != null) {
            update.setUnit(requireText(dto.getUnit(), "计量单位不能为空"));
            changed = true;
        }
        if (dto.getUnitPrice() != null) {
            update.setUnitPrice(dto.getUnitPrice().setScale(2, RoundingMode.HALF_UP));
            changed = true;
        }
        if (dto.getWarningThreshold() != null) {
            update.setWarningThreshold(dto.getWarningThreshold());
            changed = true;
        }
        if (dto.getStatus() != null) {
            update.setStatus(dto.getStatus());
            changed = true;
        }
        // SKU 编码建档后不可变更
        if (changed) {
            inventoryItemMapper.updateById(update);
        }
        return requireItemVO(itemId);
    }

    @Override
    public PageResult<InventoryItemVO> listItems(Integer category, String keyword, Integer status,
                                                 boolean lowStockOnly, long pageNum, long pageSize) {
        Page<InventoryItemVO> page = new Page<>(normalizePageNum(pageNum), normalizePageSize(pageSize));
        IPage<InventoryItemVO> result = inventoryItemMapper.selectInventoryPage(
                page, category, trimToNull(keyword), status, lowStockOnly);
        return PageResult.of(result);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public InventoryItemVO stockIn(Long itemId, StockChangeDTO dto, Long operatorId) {
        int changeType = dto.getChangeType() == null ? -1 : dto.getChangeType();
        if (changeType != CHANGE_TYPE_PURCHASE_IN && changeType != CHANGE_TYPE_GAIN) {
            throw new BizException(BizCode.PARAM_ERROR, "入库变动类型仅支持采购入库(1)或盘盈调增(3)");
        }
        int quantity = requirePositiveQuantity(dto.getQuantity());
        requireItemEntity(itemId);
        verifyOperator(operatorId);

        if (inventoryItemMapper.increaseStock(itemId, quantity) == 0) {
            throw new BizException(BizCode.NOT_FOUND, "药品不存在或已删除");
        }
        InventoryItemVO after = requireItemVO(itemId);
        int afterQty = after.getStockQty();
        String refBizType = changeType == CHANGE_TYPE_PURCHASE_IN ? REF_PURCHASE : REF_ADJUST;
        writeStockLog(itemId, changeType, quantity, afterQty - quantity, afterQty,
                refBizType, null, operatorId, dto.getRemark());
        return after;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public InventoryItemVO stockAdjust(Long itemId, StockChangeDTO dto, Long operatorId) {
        int changeType = dto.getChangeType() == null ? -1 : dto.getChangeType();
        if (changeType != CHANGE_TYPE_LOSS) {
            throw new BizException(BizCode.PARAM_ERROR, "调减变动类型仅支持盘亏/报损(4)");
        }
        int quantity = requirePositiveQuantity(dto.getQuantity());
        requireItemEntity(itemId);
        verifyOperator(operatorId);

        if (inventoryItemMapper.decreaseStock(itemId, quantity) == 0) {
            throw new BizException(BizCode.STOCK_INSUFFICIENT, "库存不足，无法调减");
        }
        InventoryItemVO after = requireItemVO(itemId);
        int afterQty = after.getStockQty();
        writeStockLog(itemId, CHANGE_TYPE_LOSS, -quantity, afterQty + quantity, afterQty,
                REF_ADJUST, null, operatorId, dto.getRemark());
        return after;
    }

    @Override
    public PageResult<StockLogVO> listStockLogs(Long itemId, Integer changeType, LocalDate startDate, LocalDate endDate,
                                                long pageNum, long pageSize) {
        Page<StockLogVO> page = new Page<>(normalizePageNum(pageNum), normalizePageSize(pageSize));
        IPage<StockLogVO> result = stockLogMapper.selectLogPage(page, itemId, changeType,
                startDate == null ? null : startDate.atStartOfDay(),
                endDate == null ? null : endDate.plusDays(1).atStartOfDay());
        return PageResult.of(result);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ItemSnapshotDTO deductStockForPrescription(Long itemId, Integer quantity, Long emrId, Long operatorId) {
        if (itemId == null) {
            throw new BizException(BizCode.PARAM_ERROR, "药品ID不能为空");
        }
        int qty = requirePositiveQuantity(quantity);
        if (emrId == null) {
            throw new BizException(BizCode.PARAM_ERROR, "关联病历ID不能为空");
        }
        verifyOperator(operatorId);

        if (inventoryItemMapper.deductStock(itemId, qty) == 0) {
            // 影响行数为 0：区分「不存在」「已下架」「库存不足」，供模块 B 精准提示
            InventoryItem current = inventoryItemMapper.selectById(itemId);
            if (current == null || Integer.valueOf(StatusConstants.DELETED).equals(current.getIsDeleted())) {
                throw new BizException(BizCode.NOT_FOUND, "药品不存在或已删除");
            }
            if (!Integer.valueOf(STATUS_ON_SHELF).equals(current.getStatus())) {
                throw new BizException(BizCode.ITEM_OFF_SHELF, "药品已下架，无法开具处方");
            }
            throw new BizException(BizCode.STOCK_INSUFFICIENT, "药品库存不足");
        }

        InventoryItem after = inventoryItemMapper.selectById(itemId);
        if (after == null) {
            throw new BizException(BizCode.NOT_FOUND, "药品不存在或已删除");
        }
        int afterQty = after.getStockQty();
        writeStockLog(itemId, CHANGE_TYPE_PRESCRIPTION_OUT, -qty, afterQty + qty, afterQty,
                REF_EMR, emrId, operatorId, "处方出库，关联病历#" + emrId);
        return new ItemSnapshotDTO(itemId, after.getItemName(), after.getUnitPrice(), afterQty);
    }

    private String requireText(String value, String message) {
        if (value == null || value.trim().isEmpty()) {
            throw new BizException(BizCode.PARAM_ERROR, message);
        }
        return value.trim();
    }

    private void writeStockLog(Long itemId, Integer changeType, Integer changeQty, Integer beforeQty, Integer afterQty,
                               String refBizType, Long refBizId, Long operatorId, String remark) {
        StockLog log = new StockLog();
        log.setItemId(itemId);
        log.setChangeType(changeType);
        log.setChangeQty(changeQty);
        log.setBeforeQty(beforeQty);
        log.setAfterQty(afterQty);
        log.setRefBizType(refBizType);
        log.setRefBizId(refBizId);
        log.setOperatorId(operatorId);
        log.setRemark(remark == null ? "" : remark.trim());
        stockLogMapper.insert(log);
    }

    private InventoryItem requireItemEntity(Long itemId) {
        InventoryItem item = itemId == null ? null : inventoryItemMapper.selectById(itemId);
        if (item == null || Integer.valueOf(StatusConstants.DELETED).equals(item.getIsDeleted())) {
            throw new BizException(BizCode.NOT_FOUND, "药品不存在或已删除");
        }
        return item;
    }

    private InventoryItemVO requireItemVO(Long itemId) {
        InventoryItemVO vo = inventoryItemMapper.selectInventoryById(itemId);
        if (vo == null) {
            throw new BizException(BizCode.NOT_FOUND, "药品不存在或已删除");
        }
        return vo;
    }

    private void verifyOperator(Long operatorId) {
        if (operatorId == null) {
            throw new BizException(BizCode.PARAM_ERROR, "操作人不能为空");
        }
        if (userFacadeService.getUserSimpleById(operatorId) == null) {
            throw new BizException(BizCode.NOT_FOUND, "操作人不存在");
        }
    }

    private int requirePositiveQuantity(Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new BizException(BizCode.PARAM_ERROR, "变动数量必须为正整数");
        }
        return quantity;
    }

    private long normalizePageNum(long pageNum) {
        return pageNum < 1 ? 1 : pageNum;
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
