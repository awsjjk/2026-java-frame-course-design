package com.petcare.finance.service;

import com.petcare.finance.model.vo.ReportOverviewVO;

public interface ReportService {

    /**
     * 院务统计报表：营收总额、近 N 天趋势、高频用药 Top 10、低库存告警数
     *
     * @param days 统计天数，默认 7，允许 1~90
     */
    ReportOverviewVO getOverview(Integer days);
}
