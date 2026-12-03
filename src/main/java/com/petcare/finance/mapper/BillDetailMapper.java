package com.petcare.finance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.petcare.finance.model.entity.BillDetail;
import com.petcare.finance.model.vo.TopMedicineVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface BillDetailMapper extends BaseMapper<BillDetail> {

    /**
     * 批量写入费用明细（一次 SQL，保证账单主从写入的原子性）
     */
    int insertBatch(@Param("list") List<BillDetail> list);

    /**
     * 高频用药 Top 10：统计区间内已支付门诊账单中关联药品的消耗量与金额（D10）
     */
    List<TopMedicineVO> selectTopMedicines(@Param("start") LocalDateTime start,
                                           @Param("end") LocalDateTime end);
}
