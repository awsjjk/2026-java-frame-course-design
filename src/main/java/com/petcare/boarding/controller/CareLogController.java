package com.petcare.boarding.controller;

import com.petcare.boarding.model.dto.CareLogCreateDTO;
import com.petcare.boarding.model.vo.CareLogVO;
import com.petcare.boarding.service.CareLogService;
import com.petcare.common.annotation.AuditLog;
import com.petcare.common.annotation.RequireRole;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.result.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/boarding-orders/{orderId}/care-logs")
public class CareLogController {

    private final CareLogService careLogService;

    public CareLogController(CareLogService careLogService) {
        this.careLogService = careLogService;
    }

    @PostMapping
    @RequireRole({RoleCode.STAFF, RoleCode.ADMIN})
    @AuditLog(module = "BOARDING", action = "提交每日照护日志")
    public Result<CareLogVO> create(@PathVariable Long orderId, @Valid @RequestBody CareLogCreateDTO req) {
        return Result.success(careLogService.createLog(orderId, req));
    }

    @GetMapping
    public Result<List<CareLogVO>> list(@PathVariable Long orderId) {
        return Result.success(careLogService.listLogs(orderId));
    }
}