package com.petcare.finance.controller;

import com.petcare.common.annotation.RequireRole;
import com.petcare.common.constant.RoleCode;
import com.petcare.common.result.Result;
import com.petcare.finance.model.vo.ReportOverviewVO;
import com.petcare.finance.service.ReportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    /**
     * D10 院务统计报表（仅管理员）：营收分类汇总、近 N 天趋势、高频用药 Top 10、低库存告警数
     */
    @RequireRole({RoleCode.ADMIN})
    @GetMapping("/overview")
    public Result<ReportOverviewVO> overview(@RequestParam(required = false) Integer days) {
        return Result.success(reportService.getOverview(days));
    }
}
