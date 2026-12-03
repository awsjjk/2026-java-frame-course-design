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

/**
 * 宠物免疫与驱虫记录控制器。
 * <p>
 * 提供疫苗/驱虫接种记录录入、历史分页查询及 30 天到期预警列表查询接口。
 */
@RestController
@RequestMapping("/api/vaccines")
public class VaccineController {

    private final VaccineService vaccineService;

    public VaccineController(VaccineService vaccineService) {
        this.vaccineService = vaccineService;
    }

    /**
     * 录入宠物免疫或驱虫接种记录接口。
     *
     * @param dto 接种记录参数
     * @return 新录入的接种记录视图
     */
    @RequireRole({RoleCode.DOCTOR, RoleCode.STAFF, RoleCode.ADMIN})
    @AuditLog(module = "USER", action = "录入免疫驱虫记录")
    @PostMapping
    public Result<VaccineRecordVO> createVaccine(@Validated @RequestBody VaccineCreateDTO dto) {
        return Result.success(vaccineService.createVaccine(dto, UserContext.getUserId()));
    }

    /**
     * 分页查询宠物免疫驱虫记录接口。
     *
     * @param petId    宠物 ID 筛选（可选）
     * @param pageNum  当前页码
     * @param pageSize 每页条数
     * @return 免疫驱虫记录分页结果
     */
    @GetMapping
    public Result<PageResult<VaccineRecordVO>> listVaccines(
            @RequestParam(required = false) Long petId,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(vaccineService.listVaccines(petId, pageNum, pageSize, UserContext.getUserId(), UserContext.getRoleCode()));
    }

    /**
     * 分页查询 30 天内到期或已过期的免疫预警记录接口。
     *
     * @param pageNum  当前页码
     * @param pageSize 每页条数
     * @return 免疫预警分页结果
     */
    @GetMapping("/alerts")
    public Result<PageResult<VaccineRecordVO>> listAlerts(
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(vaccineService.listAlerts(pageNum, pageSize, UserContext.getUserId(), UserContext.getRoleCode()));
    }
}
