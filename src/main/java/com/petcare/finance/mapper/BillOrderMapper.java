package com.petcare.finance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petcare.finance.model.entity.BillOrder;
import com.petcare.finance.model.vo.BillDetailVO;
import com.petcare.finance.model.vo.BillVO;
import com.petcare.finance.model.vo.RevenueTrendVO;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface BillOrderMapper extends BaseMapper<BillOrder> {

    /**
     * 账单分页检索（D06）
     */
    IPage<BillVO> selectBillPage(Page<BillVO> page,
                                 @Param("ownerId") Long ownerId,
                                 @Param("payStatus") Integer payStatus,
                                 @Param("bizType") Integer bizType,
                                 @Param("keyword") String keyword);

    /**
     * 账单详情，resultMap collection 级联返回 bill_detail 列表（D07）
     */
    BillDetailVO selectBillDetail(@Param("billId") Long billId);

    /**
     * 幂等支付核销：仅 pay_status = 0 可更新，返回影响行数（D08）
     */
    int markPaid(@Param("billId") Long billId,
                 @Param("payMethod") Integer payMethod,
                 @Param("operatorId") Long operatorId);

    /**
     * 作废未支付账单：仅 pay_status = 0 可更新（D09）
     */
    int voidBill(@Param("billId") Long billId);

    /**
     * 统计区间内某业务来源的已支付营收（D10）
     */
    BigDecimal sumPaidAmount(@Param("bizType") Integer bizType,
                             @Param("start") LocalDateTime start,
                             @Param("end") LocalDateTime end);

    /**
     * 按日统计区间内的已支付营收趋势（D10）
     */
    List<RevenueTrendVO> selectRevenueTrend(@Param("start") LocalDateTime start,
                                            @Param("end") LocalDateTime end);
}
