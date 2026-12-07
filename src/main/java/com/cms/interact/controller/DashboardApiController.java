package com.cms.interact.controller;

import com.cms.common.annotation.RequiresPerm;
import com.cms.common.result.Result;
import com.cms.interact.service.DashboardService;
import com.cms.interact.vo.DashboardStatsVO;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/dashboard")
public class DashboardApiController {
  private final DashboardService service;

  public DashboardApiController(DashboardService service) {
    this.service = service;
  }

  @GetMapping("/stats")
  @RequiresPerm("cms:dashboard:view")
  public Result<DashboardStatsVO> stats(
      @RequestParam(value = "days", defaultValue = "7") int days) {
    return Result.ok(service.stats(days));
  }
}
