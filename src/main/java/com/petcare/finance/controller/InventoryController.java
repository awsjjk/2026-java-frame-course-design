package com.petcare.finance.controller;

import com.petcare.common.annotation.AuditLog;
import com.petcare.common.annotation.RequireRole;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.context.UserContext;
import com.petcare.common.result.PageResult;
import com.petcare.common.result.Result;
import com.petcare.finance.model.dto.InventorySaveDTO;
import com.petcare.finance.model.dto.StockChangeDTO;
import com.petcare.finance.model.vo.InventoryItemVO;
import com.petcare.finance.service.InventoryService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    /**
     * D01 新增药品/耗材主数据
     */
    @RequireRole({RoleCode.STAFF, RoleCode.ADMIN})
    @AuditLog(module = "FINANCE", action = "新增药品耗材主数据")
    @PostMapping
    public Result<InventoryItemVO> createItem(@Validated @RequestBody InventorySaveDTO dto) {
        return Result.success(inventoryService.createItem(dto));
    }

    /**
     * D01 修改单价、预警阈值、上下架状态等主数据（库存数量不可直接改，须走入库/调减）
     */
    @RequireRole({RoleCode.STAFF, RoleCode.ADMIN})
    @AuditLog(module = "FINANCE", action = "修改药品耗材主数据")
    @PutMapping("/{itemId}")
    public Result<InventoryItemVO> updateItem(@PathVariable Long itemId,
                                              @Validated @RequestBody InventorySaveDTO dto) {
        return Result.success(inventoryService.updateItem(itemId, dto));
    }

    /**
     * D02 库存分页检索（支持分类、品名/SKU、状态、低库存预警筛选）
     */
    @RequireRole({RoleCode.DOCTOR, RoleCode.STAFF, RoleCode.ADMIN})
    @GetMapping
    public Result<PageResult<InventoryItemVO>> listItems(
            @RequestParam(required = false) Integer category,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "false") boolean lowStockOnly,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(inventoryService.listItems(category, keyword, status, lowStockOnly, pageNum, pageSize));
    }

    /**
     * D03 采购入库 / 盘盈调增
     */
    @RequireRole({RoleCode.STAFF, RoleCode.ADMIN})
    @AuditLog(module = "FINANCE", action = "药品入库")
    @PostMapping("/{itemId}/stock-in")
    public Result<InventoryItemVO> stockIn(@PathVariable Long itemId,
                                           @Validated @RequestBody StockChangeDTO dto) {
        return Result.success(inventoryService.stockIn(itemId, dto, UserContext.getUserId()));
    }

    /**
     * D04 盘亏 / 报损调减
     */
    @RequireRole({RoleCode.STAFF, RoleCode.ADMIN})
    @AuditLog(module = "FINANCE", action = "药品盘亏报损")
    @PostMapping("/{itemId}/stock-adjust")
    public Result<InventoryItemVO> stockAdjust(@PathVariable Long itemId,
                                               @Validated @RequestBody StockChangeDTO dto) {
        return Result.success(inventoryService.stockAdjust(itemId, dto, UserContext.getUserId()));
    }
}
