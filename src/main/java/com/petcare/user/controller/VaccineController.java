package com.petcare.user.controller;

import com.petcare.common.annotation.AuditLog;
import com.petcare.common.annotation.RequireRole;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.context.UserContext;
import com.petcare.common.result.PageResult;
import com.petcare.common.result.Result;
import com.petcare.user.model.dto.VaccineCreateDTO;
import com.petcare.user.model.vo.VaccineRecordVO;
import com.petcare.user.service.VaccineService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/vaccines")
public class VaccineController {

    private final VaccineService vaccineService;

    public VaccineController(VaccineService vaccineService) {
        this.vaccineService = vaccineService;
    }

    @RequireRole({RoleCode.DOCTOR, RoleCode.STAFF, RoleCode.ADMIN})
    @AuditLog(module = "USER", action = "录入免疫驱虫记录")
    @PostMapping
    public Result<VaccineRecordVO> createVaccine(@Validated @RequestBody VaccineCreateDTO dto) {
        return Result.success(vaccineService.createVaccine(dto, UserContext.getUserId()));
    }

    @GetMapping
    public Result<PageResult<VaccineRecordVO>> listVaccines(
            @RequestParam(required = false) Long petId,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(vaccineService.listVaccines(petId, pageNum, pageSize, UserContext.getUserId(), UserContext.getRoleCode()));
    }

    @GetMapping("/alerts")
    public Result<PageResult<VaccineRecordVO>> listAlerts(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(vaccineService.listAlerts(pageNum, pageSize, UserContext.getUserId(), UserContext.getRoleCode()));
    }
}
