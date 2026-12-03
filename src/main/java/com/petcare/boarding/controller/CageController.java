package com.petcare.boarding.controller;

import com.petcare.boarding.model.dto.CageSaveDTO;
import com.petcare.boarding.model.dto.CageStatusDTO;
import com.petcare.boarding.model.vo.CageVO;
import com.petcare.boarding.service.CageService;
import com.petcare.common.annotation.AuditLog;
import com.petcare.common.annotation.RequireRole;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.context.UserContext;
import com.petcare.common.result.Result;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/cages")
public class CageController {

    private final CageService cageService;

    public CageController(CageService cageService) {
        this.cageService = cageService;
    }

    @PostMapping
    @RequireRole({RoleCode.STAFF, RoleCode.ADMIN})
    @AuditLog(module = "BOARDING", action = "新增寄养笼位")
    public Result<CageVO> create(@Valid @RequestBody CageSaveDTO req) {
        return Result.success(cageService.createCage(req));
    }

    @PutMapping("/{cageId}")
    @RequireRole({RoleCode.STAFF, RoleCode.ADMIN})
    @AuditLog(module = "BOARDING", action = "修改寄养笼位")
    public Result<CageVO> update(@PathVariable Long cageId, @Valid @RequestBody CageSaveDTO req) {
        return Result.success(cageService.updateCage(cageId, req));
    }

    @PutMapping("/{cageId}/status")
    @RequireRole({RoleCode.STAFF, RoleCode.ADMIN})
    @AuditLog(module = "BOARDING", action = "调整笼位状态")
    public Result<CageVO> updateStatus(@PathVariable Long cageId, @Valid @RequestBody CageStatusDTO req) {
        return Result.success(cageService.updateStatus(cageId, req));
    }

    @GetMapping("/available")
    public Result<List<CageVO>> available(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate checkInDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate checkOutDate,
            @RequestParam(required = false) Integer roomType) {
        // 员工需要看到停用/待消毒的笼位才能完成消毒、停用、启用，业主只看可预订笼位
        String roleCode = UserContext.getRoleCode();
        boolean includeAll = RoleCode.STAFF.equals(roleCode) || RoleCode.ADMIN.equals(roleCode);
        return Result.success(cageService.listAvailable(checkInDate, checkOutDate, roomType, includeAll));
    }
}