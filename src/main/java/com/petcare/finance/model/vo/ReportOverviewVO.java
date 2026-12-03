package com.petcare.finance.model.vo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 院务统计报表（D10）
 */
public class ReportOverviewVO {

    private Integer days;
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal totalRevenue;
    private BigDecimal clinicRevenue;
    private BigDecimal boardingRevenue;
    private Integer lowStockCount;
    private List<RevenueTrendVO> revenueTrend;
    private List<TopMedicineVO> topMedicines;

    public Integer getDays() {
        return days;
    }

    public void setDays(Integer days) {
        this.days = days;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }

    public void setTotalRevenue(BigDecimal totalRevenue) {
        this.totalRevenue = totalRevenue;
    }

    public BigDecimal getClinicRevenue() {
        return clinicRevenue;
    }

    public void setClinicRevenue(BigDecimal clinicRevenue) {
        this.clinicRevenue = clinicRevenue;
    }

    public BigDecimal getBoardingRevenue() {
        return boardingRevenue;
    }

    public void setBoardingRevenue(BigDecimal boardingRevenue) {
        this.boardingRevenue = boardingRevenue;
    }

    public Integer getLowStockCount() {
        return lowStockCount;
    }

    public void setLowStockCount(Integer lowStockCount) {
        this.lowStockCount = lowStockCount;
    }

    public List<RevenueTrendVO> getRevenueTrend() {
        return revenueTrend;
    }

    public void setRevenueTrend(List<RevenueTrendVO> revenueTrend) {
        this.revenueTrend = revenueTrend;
    }

    public List<TopMedicineVO> getTopMedicines() {
        return topMedicines;
    }

    public void setTopMedicines(List<TopMedicineVO> topMedicines) {
        this.topMedicines = topMedicines;
    }
}
