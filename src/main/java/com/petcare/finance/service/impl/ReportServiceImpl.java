package com.petcare.finance.service.impl;

import com.petcare.finance.mapper.BillDetailMapper;
import com.petcare.finance.mapper.BillOrderMapper;
import com.petcare.finance.mapper.InventoryItemMapper;
import com.petcare.finance.model.vo.ReportOverviewVO;
import com.petcare.finance.model.vo.RevenueTrendVO;
import com.petcare.finance.model.vo.TopMedicineVO;
import com.petcare.finance.service.ReportService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportServiceImpl implements ReportService {

    private static final int DEFAULT_DAYS = 7;
    private static final int MAX_DAYS = 90;
    private static final int BIZ_TYPE_CLINIC = 1;
    private static final int BIZ_TYPE_BOARDING = 2;

    private final BillOrderMapper billOrderMapper;
    private final BillDetailMapper billDetailMapper;
    private final InventoryItemMapper inventoryItemMapper;

    public ReportServiceImpl(BillOrderMapper billOrderMapper,
                             BillDetailMapper billDetailMapper,
                             InventoryItemMapper inventoryItemMapper) {
        this.billOrderMapper = billOrderMapper;
        this.billDetailMapper = billDetailMapper;
        this.inventoryItemMapper = inventoryItemMapper;
    }

    @Override
    public ReportOverviewVO getOverview(Integer days) {
        int range = normalizeDays(days);
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(range - 1L);
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.plusDays(1).atStartOfDay();

        BigDecimal clinicRevenue = nullSafe(billOrderMapper.sumPaidAmount(BIZ_TYPE_CLINIC, start, end));
        BigDecimal boardingRevenue = nullSafe(billOrderMapper.sumPaidAmount(BIZ_TYPE_BOARDING, start, end));

        List<RevenueTrendVO> rawTrend = billOrderMapper.selectRevenueTrend(start, end);
        Map<LocalDate, BigDecimal> amountByDate = new HashMap<>();
        if (rawTrend != null) {
            for (RevenueTrendVO point : rawTrend) {
                amountByDate.put(point.getStatDate(), nullSafe(point.getAmount()));
            }
        }
        List<RevenueTrendVO> revenueTrend = new ArrayList<>();
        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            revenueTrend.add(new RevenueTrendVO(date, amountByDate.getOrDefault(date, BigDecimal.ZERO)));
        }

        List<TopMedicineVO> topMedicines = billDetailMapper.selectTopMedicines(start, end);

        ReportOverviewVO overview = new ReportOverviewVO();
        overview.setDays(range);
        overview.setStartDate(startDate);
        overview.setEndDate(endDate);
        overview.setClinicRevenue(clinicRevenue);
        overview.setBoardingRevenue(boardingRevenue);
        overview.setTotalRevenue(clinicRevenue.add(boardingRevenue));
        overview.setLowStockCount(inventoryItemMapper.countLowStock());
        overview.setRevenueTrend(revenueTrend);
        overview.setTopMedicines(topMedicines == null ? new ArrayList<>() : topMedicines);
        return overview;
    }

    private int normalizeDays(Integer days) {
        if (days == null || days < 1) {
            return DEFAULT_DAYS;
        }
        return Math.min(days, MAX_DAYS);
    }

    private BigDecimal nullSafe(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
