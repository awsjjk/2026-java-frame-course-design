package com.petcare.finance.controller;

import com.petcare.common.annotation.RequireRole;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.result.PageResult;
import com.petcare.common.result.Result;
import com.petcare.finance.model.vo.StockLogVO;
import com.petcare.finance.service.InventoryService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/stock-logs")
public class StockLogController {

    private final InventoryService inventoryService;

    public StockLogController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    /**
     * D05 出入库流水分页查询（按药品、变动类型、时间段筛选）
     */
    @RequireRole({RoleCode.STAFF, RoleCode.ADMIN})
    @GetMapping
    public Result<PageResult<StockLogVO>> listLogs(
            @RequestParam(required = false) Long itemId,
            @RequestParam(required = false) Integer changeType,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(inventoryService.listStockLogs(itemId, changeType, startDate, endDate, pageNum, pageSize));
    }
}
